package pl.dcplugins.crates.dialog;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.util.TextUtil;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Obsługuje pobieranie wartości od gracza (nazwa, szansa, ilość, tekst hologramu itd.)
 * podczas edycji skrzynek/kluczy w GUI.
 * <p>
 * Domyślnie zaimplementowano to na czacie (niezawodne, działa na każdej wersji Paper).
 * Zobacz {@code dialog/PaperNativeDialogInput.java} - tam znajduje się referencyjna
 * implementacja z natywnym Paper Dialog API (Minecraft "dialogs"), którą można podłączyć
 * zamiast tej klasy. Jej dokładne sygnatury metod należy zweryfikować z aktualnym
 * Javadoc Paper dla wersji 1.21.11, ponieważ ten fragment API zmieniał się między snapshotami.
 */
public class InputRequestService implements Listener {

    private final JavaPlugin plugin;
    private final MessagesManager messages;
    private final String cancelCommand;
    private final Map<UUID, PendingInput> pending = new ConcurrentHashMap<>();

    /** @param commandName nazwa głównej komendy z command-settings.yml (przycisk "Anuluj") */
    public InputRequestService(JavaPlugin plugin, MessagesManager messages, String commandName) {
        this.plugin = plugin;
        this.messages = messages;
        this.cancelCommand = "/" + commandName + " cancelinput";
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void requestText(Player player, String promptRaw, Consumer<String> onInput) {
        player.closeInventory();
        pending.put(player.getUniqueId(), new PendingInput(onInput, null));
        player.sendMessage(prompt(promptRaw));
    }

    public void requestNumber(Player player, String promptRaw, Consumer<Double> onInput) {
        player.closeInventory();
        pending.put(player.getUniqueId(), new PendingInput(null, onInput));
        player.sendMessage(prompt(promptRaw));
    }

    private Component prompt(String promptRaw) {
        Component cancel = TextUtil.parse(messages.raw("input.cancel-button"))
                .clickEvent(ClickEvent.runCommand(cancelCommand));
        return TextUtil.parse(promptRaw)
                .append(Component.newline())
                .append(TextUtil.parse(messages.raw("input.prompt-hint")).append(cancel));
    }

    public void cancel(Player player) {
        pending.remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        PendingInput input = pending.get(uuid);
        if (input == null) {
            return;
        }
        event.setCancelled(true);
        String message = net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()
                .serialize(event.message());

        Bukkit.getScheduler().runTask(plugin, () -> {
            pending.remove(uuid);
            Player player = event.getPlayer();

            if (message.equalsIgnoreCase("anuluj") || message.equalsIgnoreCase("cancel")) {
                messages.send(player, "input.cancelled");
                return;
            }

            if (input.textConsumer() != null) {
                input.textConsumer().accept(message);
                return;
            }
            if (input.numberConsumer() != null) {
                try {
                    double value = Double.parseDouble(message.replace(",", "."));
                    input.numberConsumer().accept(value);
                } catch (NumberFormatException ex) {
                    messages.send(player, "input.invalid-number");
                }
            }
        });
    }

    private record PendingInput(Consumer<String> textConsumer, Consumer<Double> numberConsumer) {
    }
}
