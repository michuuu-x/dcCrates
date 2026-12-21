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
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.Nullable;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.config.RollMenuConfig;
import pl.dcplugins.crates.integration.NexoHook;
import pl.dcplugins.crates.service.HeadIconService;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.Rarity;
import pl.dcplugins.crates.service.KeyService;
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
    private final KeyService keyService;

    public RollView(RollMenuConfig menu, RaritiesConfig rarities, NumberFormatter numbers, KeyService keyService) {
        this.menu = menu;
        this.rarities = rarities;
        this.numbers = numbers;
        this.keyService = keyService;
    }

    /** Klucz ikony przedmiotu Nexo w atlasie ikon paczki. */
    public static String nexoIconKey(String nexoId) {
        return NexoHook.PREFIX + nexoId.toLowerCase(Locale.ROOT);
    }

    public int visibleSlots() {
        return menu.visibleSlots();
    }

    /**
     * Nagroda jako slot paska: przedmiot (z teksturą Nexo, jeśli to przedmiot Nexo albo klucz z wyglądem Nexo,
     * albo z ikoną głowy, jeśli to głowa gracza ze skinem),
     * liczba sztuk i kolor rzadkości.
     */
    public RollCanvas.Cell cell(CrateReward reward) {
        int amount = reward.getDisplayItem().getAmount();
        String count = amount > 1 ? numbers.format(amount) : null;
        String nexoId = keyService.nexoIdOf(reward.getDisplayItem());
        String iconKey = nexoId != null ? nexoIconKey(nexoId) : HeadIconService.iconKey(reward.getDisplayItem());
        return new RollCanvas.Cell(reward.getDisplayItem().getType(), iconKey,
                count, rarityColor(reward));
    }

    /**
     * Okno kręcenia; {@code current} = nagroda pod wskaźnikiem w każdym rzędzie. Przy jednym rzędzie nazwa jest
     * powiększona nad paskiem, przy masowym otwieraniu nad każdym rzędem ({@code mass-reward-names}) - też
     * powiększona ({@code reward-name-scale}), chyba że {@code mass-reward-names-big: false}.
     */
    public Dialog rolling(RollCanvas.Atlases atlases, Crate crate, int amount, List<Row> rows,
                          List<CrateReward> current) {
        int visible = menu.visibleSlots();
        RollCanvas canvas = new RollCanvas(atlases, RollCanvas.stripWidth(visible, atlases.scale()));
        RollCanvas.Colors colors = colors();
        boolean single = rows.size() == 1;
        boolean rowNames = !single && menu.massRewardNames();
        int nameScale = menu.massRewardNamesBig() ? menu.rewardNameScale() : 1;
        int nameLines = rowNames ? NameFont.lines(nameScale) : 0;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int line = i * (nameLines + canvas.rowLines() + ROW_GAP_LINES);
            if (rowNames && i < current.size()) {
                drawName(canvas, line, canvas.width() / 2, current.get(i), canvas.width(), nameScale);
            }
            canvas.strip(line + nameLines, visible, row.cells(), row.first(), row.scroll(), colors);
        }

        // Kilka rzędów nie mieści się na ekranie z dużym odstępem, a okna nie da się przewinąć w trakcie
        // kręcenia (każda klatka to nowe okno) - osobny, mniejszy odstęp mass-top-padding
        List<DialogBody> body = single ? topPadding(atlases, false) : padding(atlases, menu.massTopPadding());
        if (single && !current.isEmpty()) {
            // Pole tekstu szerokie jak pasek: powiększona nazwa nie zawija się przy dłuższych nazwach
            body.add(DialogBody.plainMessage(bigRewardName(atlases, current.getFirst()), RollCanvas.bodyWidth(canvas.width())));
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
                drawName(canvas, place.line() + canvas.frameLines(), place.left() + canvas.frameWidth() / 2,
                        rewards.get(i), canvas.frameNameMaxWidth());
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
        return padding(atlases, menu.topPadding(result));
    }

    private List<DialogBody> padding(RollCanvas.Atlases atlases, int padding) {
        List<DialogBody> body = new ArrayList<>();
        if (padding > 0) {
            body.add(DialogBody.plainMessage(RollCanvas.blank(atlases, padding), TEXT_BODY_WIDTH));
        }
        return body;
    }

    /** Nazwa nagrody zwykłą czcionką w rysunku (pod ramką wygranej). */
    private void drawName(RollCanvas canvas, int line, int centerX, CrateReward reward, int max) {
        drawName(canvas, line, centerX, reward, max, 1);
    }

    /**
     * Nazwa nagrody w rysunku, wyśrodkowana na {@code centerX}, czcionką powiększoną {@code scale} razy;
     * dłuższa niż {@code max} px przycięta z wielokropkiem.
     */
    private void drawName(RollCanvas canvas, int line, int centerX, CrateReward reward, int max, int scale) {
        Component name = rewardName(reward);
        // Nazwa przedmiotu tłumaczona dopiero w kliencie gracza - jej szerokość z nazwy przybliżonej
        String fallback = plainName(reward);
        int width = textWidth(canvas, name, fallback, scale);
        if (width > max) {
            // Za długa: sama nazwa bez formatowania z nagrody, przycięta z wielokropkiem
            String cut = fallback;
            do {
                name = MINI.deserialize(menu.rewardName(), Placeholder.unparsed("name", cut.strip() + ELLIPSIS));
                width = textWidth(canvas, name, fallback, scale);
                cut = cut.isEmpty() ? cut : cut.substring(0, cut.length() - 1);
            } while (width > max && !cut.isEmpty());
        }
        canvas.centeredText(line, centerX, name, width, scale);
    }

    /**
     * Szerokość tekstu tak jak liczy ją klient: każdy fragment osobno, z własnym pogrubieniem (dziedziczonym
     * z rodzica). Tłumaczona nazwa przedmiotu ma szerokość {@code fallback}.
     */
    private static int textWidth(RollCanvas canvas, Component component, String fallback, int scale) {
        return textWidth(canvas, component, fallback, scale, false);
    }

    private static int textWidth(RollCanvas canvas, Component component, String fallback, int scale, boolean parentBold) {
        TextDecoration.State state = component.decoration(TextDecoration.BOLD);
        boolean bold = state == TextDecoration.State.NOT_SET ? parentBold : state == TextDecoration.State.TRUE;
        int width = 0;
        if (component instanceof TextComponent text) {
            width += canvas.textWidth(text.content(), scale, bold);
        } else if (component instanceof TranslatableComponent) {
            width += canvas.textWidth(fallback, scale, bold);
        }
        for (Component child : component.children()) {
            width += textWidth(canvas, child, fallback, scale, bold);
        }
        return width;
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
        ItemMeta meta = reward.getDisplayItem().getItemMeta();
        Component custom = meta != null && meta.hasCustomName() ? meta.customName() : null;
        if (custom != null) return PlainTextComponentSerializer.plainText().serialize(custom);
        // Nazwa z komponentu item_name (np. przedmioty Nexo) - bez niej szerokość liczona z nazwy materiału
        Component itemName = meta != null && meta.hasItemName() ? meta.itemName() : null;
        if (itemName != null && !(itemName instanceof TranslatableComponent)) {
            return PlainTextComponentSerializer.plainText().serialize(itemName);
        }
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
