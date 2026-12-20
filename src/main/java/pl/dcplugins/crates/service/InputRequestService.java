package pl.dcplugins.crates.service;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.util.TextUtil;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Pobiera wartości od gracza podczas edycji skrzynek/kluczy w GUI - wyłącznie przez natywne
 * okna dialogowe Paper (nigdy przez czat ani przeklikiwanie przycisku):
 * <ul>
 *     <li>{@link #requestText} / {@link #requestNumber} - pole tekstowe z przyciskami "Zapisz" / "Anuluj",</li>
 *     <li>{@link #requestChoice} - przycisk na każdą opcję, kliknięcie od razu ją wybiera,</li>
 *     <li>{@link #requestRange} - suwak liczby całkowitej z przyciskami "Zapisz" / "Anuluj".</li>
 * </ul>
 * "Anuluj" (albo Esc) wraca do menu, z którego padło pytanie. Wybrana wartość trafia do callbacku
 * na głównym wątku; callback sam otwiera menu ponownie.
 */
public class InputRequestService {

    /** Id opcji "domyślny (z config.yml)" w oknach wyboru. */
    public static final String DEFAULT_CHOICE = "";
    private static final String INPUT_KEY = "value";

    private final JavaPlugin plugin;
    private final MessagesManager messages;
    private final ConfigManager config;

    /**
     * Opcja okna wyboru: {@code id} trafia do callbacku, {@code label} (MiniMessage) jest na przycisku,
     * {@code description} (MiniMessage, pusty = brak) to opis po najechaniu na przycisk.
     */
    public record Choice(String id, String label, String description) {
        public Choice(String id, String label) {
            this(id, label, "");
        }
    }

    public InputRequestService(JavaPlugin plugin, MessagesManager messages, ConfigManager config) {
        this.plugin = plugin;
        this.messages = messages;
        this.config = config;
    }

    public void requestText(Player player, String promptRaw, Consumer<String> onInput) {
        Inventory menu = takeMenu(player);
        showText(player, promptRaw, "", menu, onInput);
    }

    public void requestNumber(Player player, String promptRaw, Consumer<Double> onInput) {
        Inventory menu = takeMenu(player);
        showText(player, promptRaw, "", menu, new NumberHandler(player, promptRaw, menu, onInput));
    }

    /** Okno z przyciskiem na każdą opcję; aktualna ({@code currentId}) ma wyróżniony wygląd. */
    public void requestChoice(Player player, String promptRaw, List<Choice> choices, @Nullable String currentId,
                              Consumer<String> onPick) {
        Inventory menu = takeMenu(player);
        int width = config.getInputDialogChoiceButtonWidth();
        List<ActionButton> buttons = new ArrayList<>();
        for (Choice choice : choices) {
            String format = messages.raw(choice.id().equals(currentId) ? "input.choice-current" : "input.choice-option");
            Component label = TextUtil.parse(format, Map.of("option", choice.label()));
            Component tooltip = choice.description() == null || choice.description().isBlank()
                    ? null : TextUtil.parse(choice.description());
            buttons.add(button(label, tooltip, width, (response, audience) -> onMain(() -> onPick.accept(choice.id()))));
        }
        int columns = Math.clamp(config.getInputDialogChoiceColumns(), 1, Math.max(1, buttons.size()));
        player.showDialog(Dialog.create(factory -> factory.empty()
                .base(base(promptRaw, List.of()))
                .type(DialogType.multiAction(buttons)
                        .exitAction(cancelButton(player, menu))
                        .columns(columns)
                        .build())));
    }

    /** Suwak liczby całkowitej od {@code min} do {@code max}. */
    public void requestRange(Player player, String promptRaw, int min, int max, int initial, Consumer<Integer> onInput) {
        Inventory menu = takeMenu(player);
        DialogInput slider = DialogInput.numberRange(INPUT_KEY, messages.get("input.label"), min, Math.max(min, max))
                .width(config.getInputDialogWidth())
                .step(1f)
                .initial((float) Math.clamp(initial, min, Math.max(min, max)))
                .labelFormat(messages.raw("input.range-format"))
                .build();
        ActionButton save = button(messages.get("input.save-button"), 0, (response, audience) -> {
            Float value = response.getFloat(INPUT_KEY);
            onMain(() -> onInput.accept(value == null ? initial : Math.round(value)));
        });
        player.showDialog(Dialog.create(factory -> factory.empty()
                .base(base(promptRaw, List.of(slider)))
                .type(DialogType.confirmation(save, cancelButton(player, menu)))));
    }

    private void showText(Player player, String promptRaw, String initial, @Nullable Inventory menu,
                          Consumer<String> onValue) {
        DialogInput field = DialogInput.text(INPUT_KEY, messages.get("input.label"))
                .width(config.getInputDialogWidth())
                .initial(initial)
                .maxLength(config.getInputDialogMaxLength())
                .build();
        ActionButton save = button(messages.get("input.save-button"), 0, (response, audience) -> {
            String value = response.getText(INPUT_KEY);
            onMain(() -> onValue.accept(value == null ? "" : value));
        });
        player.showDialog(Dialog.create(factory -> factory.empty()
                .base(base(promptRaw, List.of(field)))
                .type(DialogType.confirmation(save, cancelButton(player, menu)))));
    }

    private DialogBase base(String promptRaw, List<DialogInput> inputs) {
        return DialogBase.builder(messages.get("input.title"))
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .body(List.of(DialogBody.plainMessage(TextUtil.parse(promptRaw), config.getInputDialogWidth())))
                .inputs(inputs)
                .build();
    }

    /** "Anuluj" - też akcja wyjścia, wykonywana po Esc. */
    private ActionButton cancelButton(Player player, @Nullable Inventory menu) {
        return button(messages.get("input.cancel-button"), 0, (response, audience) -> onMain(() -> {
            messages.send(player, "input.cancelled");
            reopen(player, menu);
        }));
    }

    private ActionButton button(Component label, int width, DialogActionCallback callback) {
        return button(label, null, width, callback);
    }

    /**
     * @param tooltip opis po najechaniu na przycisk; null = brak
     * @param width   szerokość przycisku; 0 = domyślna
     */
    private ActionButton button(Component label, @Nullable Component tooltip, int width, DialogActionCallback callback) {
        ClickCallback.Options options = ClickCallback.Options.builder()
                .uses(1)
                .lifetime(Duration.ofMinutes(config.getInputDialogLifetimeMinutes()))
                .build();
        ActionButton.Builder builder = ActionButton.builder(label)
                .action(DialogAction.customClick(callback, options));
        if (width > 0) builder.width(width);
        if (tooltip != null) builder.tooltip(tooltip);
        return builder.build();
    }

    private void onMain(Runnable task) {
        if (Bukkit.isPrimaryThread()) {
            task.run();
        } else {
            Bukkit.getScheduler().runTask(plugin, task);
        }
    }

    /** Zamyka menu otwarte w chwili pytania i zwraca je (wraca po anulowaniu) albo {@code null}. */
    private static @Nullable Inventory takeMenu(Player player) {
        Inventory top = player.getOpenInventory().getTopInventory();
        Inventory menu = top.getHolder() != null && top.getType() != InventoryType.CRAFTING ? top : null;
        player.closeInventory();
        return menu;
    }

    private static void reopen(Player player, @Nullable Inventory menu) {
        if (menu != null && player.isOnline()) player.openInventory(menu);
    }

    /** Parsuje liczbę; przy błędzie pokazuje okno jeszcze raz z wpisanym tekstem. */
    private final class NumberHandler implements Consumer<String> {
        private final Player player;
        private final String promptRaw;
        private final @Nullable Inventory menu;
        private final Consumer<Double> onInput;

        private NumberHandler(Player player, String promptRaw, @Nullable Inventory menu, Consumer<Double> onInput) {
            this.player = player;
            this.promptRaw = promptRaw;
            this.menu = menu;
            this.onInput = onInput;
        }

        @Override
        public void accept(String raw) {
            double value;
            try {
                value = Double.parseDouble(raw.trim().replace(",", "."));
                if (!Double.isFinite(value)) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                messages.send(player, "input.invalid-number");
                showText(player, promptRaw, raw, menu, this);
                return;
            }
            onInput.accept(value);
        }
    }
}
