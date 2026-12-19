package pl.dcplugins.crates.gui;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.Nullable;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.config.RollMenuConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.Rarity;
import pl.dcplugins.crates.service.NumberFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Okna animacji ROLL: okno kręcenia (pasek slotów, nazwa nagrody pod wskaźnikiem, przycisk "Pomiń") i okno
 * wygranej (ramki z nagrodami, ile kluczy zostało, przyciski "Odbierz" i "Otwórz ponownie").
 * Kliknięcia wracają jako zdarzenie z kluczem {@link #SKIP}, {@link #CLAIM} albo {@link #OPEN_AGAIN}.
 */
public class RollView {

    public static final Key SKIP = Key.key("dccrates", "roll_skip");
    public static final Key CLAIM = Key.key("dccrates", "roll_claim");
    public static final Key OPEN_AGAIN = Key.key("dccrates", "roll_open_again");

    /** Rząd paska: nagrody, indeks nagrody pod wskaźnikiem na starcie i przesunięcie w px. */
    public record Row(List<RollCanvas.Cell> cells, int first, int scroll) {
    }

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final String ELLIPSIS = "...";
    /** Pusta linia między rzędami paska przy masowym otwieraniu. */
    private static final int ROW_GAP_LINES = 1;
    private static final int TEXT_BODY_WIDTH = 300;

    private final RollMenuConfig menu;
    private final RaritiesConfig rarities;
    private final NumberFormatter numbers;

    public RollView(RollMenuConfig menu, RaritiesConfig rarities, NumberFormatter numbers) {
        this.menu = menu;
        this.rarities = rarities;
        this.numbers = numbers;
    }

    public int visibleSlots() {
        return menu.visibleSlots();
    }

    /** Nagroda jako slot paska: przedmiot, liczba sztuk i kolor rzadkości. */
    public RollCanvas.Cell cell(CrateReward reward) {
        int amount = reward.getDisplayItem().getAmount();
        String count = amount > 1 ? numbers.format(amount) : null;
        return new RollCanvas.Cell(reward.getDisplayItem().getType(), count, rarityColor(reward));
    }

    /** Okno kręcenia; {@code currentName} = nazwa nagrody pod wskaźnikiem (tylko przy pojedynczym otwieraniu). */
    public Dialog rolling(RollCanvas.Atlases atlases, Crate crate, int amount, List<Row> rows,
                          @Nullable CrateReward current) {
        int visible = menu.visibleSlots();
        RollCanvas canvas = new RollCanvas(atlases, RollCanvas.stripWidth(visible, atlases.scale()));
        RollCanvas.Colors colors = colors();
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            canvas.strip(i * (canvas.rowLines() + ROW_GAP_LINES), visible, row.cells(), row.first(), row.scroll(), colors);
        }

        List<DialogBody> body = topPadding(atlases, false);
        if (current != null) {
            // Pole tekstu szerokie jak pasek: powiększona nazwa nie zawija się przy dłuższych nazwach
            body.add(DialogBody.plainMessage(bigRewardName(atlases, current), RollCanvas.bodyWidth(canvas.width())));
        }
        body.add(DialogBody.plainMessage(canvas.build(), RollCanvas.bodyWidth(canvas.width())));

        RollMenuConfig.Button skip = menu.skipButton();
        ActionButton skipButton = button(skip, SKIP);
        DialogBase base = DialogBase.builder(title(crate, amount))
                .canCloseWithEscape(true)
                // Okno nie pauzuje gry: Paper wymaga tego przy after_action NONE, a gra w tle i tak toczy się dalej
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(body)
                .build();
        return Dialog.create(factory -> factory.empty()
                .base(base)
                // Jeden przycisk "Pomiń" (też pod Esc); w multiAction przycisk wyjścia był rysowany drugi raz
                .type(DialogType.notice(skipButton)));
    }

    /** Okno wygranej; bez kluczy zostaje sam przycisk "Odbierz". */
    public Dialog result(RollCanvas.Atlases atlases, Crate crate, List<CrateReward> rewards, int keysLeft) {
        int perRow = Math.min(rewards.size(), menu.framesPerRow());
        while (perRow > 1 && !RollCanvas.fits(RollCanvas.framesWidth(perRow, atlases.scale()))) perRow--;
        // Rysunek tak szeroki jak pasek albo rząd ramek - inaczej linia się zawija i ramki na siebie nachodzą
        int width = Math.max(RollCanvas.stripWidth(menu.visibleSlots(), atlases.scale()),
                RollCanvas.framesWidth(perRow, atlases.scale()));
        RollCanvas canvas = new RollCanvas(atlases, width);
        RollCanvas.Colors colors = colors();
        List<RollCanvas.Cell> cells = rewards.stream().map(this::cell).toList();
        List<RollCanvas.FramePlace> places = canvas.frames(0, cells, colors, perRow);

        List<DialogBody> body = topPadding(atlases, true);
        if (rewards.size() > 1) {
            // Kilka ramek obok siebie: nazwy pod ramkami w rysunku, przycięte do szerokości ramki
            for (int i = 0; i < rewards.size(); i++) {
                RollCanvas.FramePlace place = places.get(i);
                drawFrameName(canvas, place.line() + canvas.frameLines(), place.left() + canvas.frameWidth() / 2,
                        rewards.get(i));
            }
            body.add(DialogBody.plainMessage(canvas.build(), RollCanvas.bodyWidth(canvas.width())));
        } else {
            body.add(DialogBody.plainMessage(canvas.build(), RollCanvas.bodyWidth(canvas.width())));
            body.add(DialogBody.plainMessage(rewardName(rewards.getFirst()), TEXT_BODY_WIDTH));
        }
        String keysLine = menu.keysLeft(keysLeft);
        if (!keysLine.isBlank()) {
            body.add(DialogBody.plainMessage(MINI.deserialize(keysLine,
                    Placeholder.unparsed("amount", numbers.format(keysLeft))), TEXT_BODY_WIDTH));
        }

        ActionButton claim = button(menu.claimButton(), CLAIM);
        List<ActionButton> buttons = new ArrayList<>();
        if (keysLeft > 0) {
            buttons.add(button(menu.openAgainButton(), OPEN_AGAIN));
        }
        DialogBase base = DialogBase.builder(title(crate, rewards.size()))
                .canCloseWithEscape(true)
                // Okno nie pauzuje gry: Paper wymaga tego przy after_action NONE, a gra w tle i tak toczy się dalej
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.CLOSE)
                .body(body)
                .build();
        return Dialog.create(factory -> factory.empty()
                .base(base)
                // "Odbierz" tylko jako przycisk wyjścia (na dole, też pod Esc) - w liście byłby drugi raz
                .type(buttons.isEmpty() ? DialogType.notice(claim)
                        : DialogType.multiAction(buttons).exitAction(claim).columns(buttons.size()).build()));
    }

    /** Nazwa nagrody według {@code reward-name} z dopiskiem liczby sztuk. */
    /**
     * Nazwa nagrody nad paskiem powiększoną czcionką z paczki ({@code reward-name-scale}). Okno liczy wysokość
     * akapitu z liczby linii, więc pod nazwą są puste linie na resztę wysokości powiększonych znaków.
     */
    private Component bigRewardName(RollCanvas.Atlases atlases, CrateReward reward) {
        int scale = menu.rewardNameScale();
        Component name = rewardName(reward);
        if (scale <= 1) return name;
        TextComponent.Builder result = Component.text()
                .append(Component.text().font(atlases.icons().nameFont()).append(name));
        for (int i = 1; i < NameFont.lines(scale); i++) {
            result.append(Component.newline()).append(Component.text(" "));
        }
        return result.build();
    }

    public Component rewardName(CrateReward reward) {
        return MINI.deserialize(rewardNameFormat(reward), Placeholder.component("name", nameOf(reward)),
                amountResolver(reward));
    }

    /** Odstęp od góry okna ({@code top-padding}) spychający treść na środek ekranu. */
    private List<DialogBody> topPadding(RollCanvas.Atlases atlases, boolean result) {
        List<DialogBody> body = new ArrayList<>();
        int padding = menu.topPadding(result);
        if (padding > 0) {
            body.add(DialogBody.plainMessage(RollCanvas.blank(atlases, padding), TEXT_BODY_WIDTH));
        }
        return body;
    }

    private void drawFrameName(RollCanvas canvas, int line, int centerX, CrateReward reward) {
        Component name = rewardName(reward);
        // Szerokość liczona z nazwy przybliżonej: nazwa przedmiotu jest tłumaczona dopiero w kliencie gracza
        String plain = plainName(reward) + (reward.getDisplayItem().getAmount() > 1
                ? PlainTextComponentSerializer.plainText().serialize(MINI.deserialize(menu.amountSuffix(), amountResolver(reward)))
                : "");
        int max = canvas.frameNameMaxWidth();
        if (canvas.textWidth(plain, false) > max) {
            // Za długa: sama nazwa bez formatowania z nagrody, przycięta z wielokropkiem
            String cut = plainName(reward);
            while (!cut.isEmpty() && canvas.textWidth(cut + ELLIPSIS, false) > max) {
                cut = cut.substring(0, cut.length() - 1);
            }
            plain = cut.strip() + ELLIPSIS;
            name = MINI.deserialize(menu.rewardName(), Placeholder.unparsed("name", plain));
        }
        canvas.centeredText(line, centerX, name, plain, false);
    }

    private String rewardNameFormat(CrateReward reward) {
        return reward.getDisplayItem().getAmount() > 1 ? menu.rewardName() + menu.amountSuffix() : menu.rewardName();
    }

    private TagResolver amountResolver(CrateReward reward) {
        return Placeholder.unparsed("amount", numbers.format(reward.getDisplayItem().getAmount()));
    }

    /** Nazwa z nagrody, a bez niej nazwa przedmiotu w języku gracza (własna nazwa przedmiotu albo tłumaczenie). */
    private static Component nameOf(CrateReward reward) {
        String name = reward.getDisplayName();
        return hasName(reward, name) ? MINI.deserialize(name) : reward.getDisplayItem().effectiveName();
    }

    /** Nazwa bez formatowania do liczenia szerokości; tłumaczenie przybliżone nazwą materiału ("Grass Block"). */
    private static String plainName(CrateReward reward) {
        String name = reward.getDisplayName();
        if (hasName(reward, name)) return PlainTextComponentSerializer.plainText().serialize(MINI.deserialize(name));
        Component custom = reward.getDisplayItem().getItemMeta() != null
                ? reward.getDisplayItem().getItemMeta().customName() : null;
        if (custom != null) return PlainTextComponentSerializer.plainText().serialize(custom);
        StringBuilder result = new StringBuilder();
        for (String word : reward.getDisplayItem().getType().name().toLowerCase(Locale.ROOT).split("_")) {
            if (word.isEmpty()) continue;
            if (!result.isEmpty()) result.append(' ');
            result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return result.toString();
    }

    /**
     * Czy nagroda ma własną nazwę. Nazwa równa nazwie materiału ({@code DIRT}) to nazwa zapisana przez edytor
     * przy dodaniu przedmiotu bez nazwy - wtedy lepsza jest nazwa przedmiotu w języku gracza.
     */
    private static boolean hasName(CrateReward reward, @Nullable String name) {
        return name != null && !name.isBlank() && !name.strip().equalsIgnoreCase(reward.getDisplayItem().getType().name());
    }

    private Component title(Crate crate, int amount) {
        String format = amount > 1 ? menu.massTitle() : menu.title();
        return MINI.deserialize(format,
                Placeholder.parsed("crate_name", crate.getDisplayName() != null ? crate.getDisplayName() : crate.getId()),
                Placeholder.unparsed("amount", numbers.format(amount)));
    }

    private TextColor rarityColor(CrateReward reward) {
        Rarity rarity = rarities.get(reward.getRarityId());
        TextColor color = rarity != null && rarity.getColor() != null ? TextColor.fromHexString(rarity.getColor()) : null;
        return color != null ? color : menu.color("default-slot", "#8B8B8B");
    }

    private RollCanvas.Colors colors() {
        return new RollCanvas.Colors(
                menu.color("strip", "#FFFFFF"),
                menu.color("marker", "#FFFFFF"),
                menu.color("panel", "#FFFFFF"),
                menu.color("count", "#FFFFFF"));
    }

    private static ActionButton button(RollMenuConfig.Button button, Key key) {
        return ActionButton.builder(MINI.deserialize(button.text()))
                .width(button.width())
                .action(DialogAction.customClick(key, null))
                .build();
    }
}
