package pl.dcplugins.crates.gui;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Rysunek okna ROLL złożony z linii tekstu: każdy element to znak czcionki z paczki ustawiony w poziomie
 * znakami odstępu, a w pionie stałym przesunięciem zapisanym w czcionce. Każda linia jest dopełniona do tej
 * samej szerokości, więc okno (które wyśrodkowuje każdą linię osobno) nie przesuwa elementów.
 * <p>
 * Wymiary z {@link RollLayout} są mnożone przez skalę okna ({@code scale} w menus/roll.yml), w której zbudowano
 * tekstury i czcionki paczki. Elementy rysowane są linia po linii, w kolejności dodania — później dodany przykrywa
 * wcześniejszy.
 */
public final class RollCanvas {

    /** Atlasy zbudowane razem z paczką zasobów i skala, w której je zbudowano. */
    public record Atlases(DialogAtlas dialog, IconAtlas icons, int scale) {
    }

    /**
     * Nagroda do narysowania: przedmiot, klucz własnej ikony ({@code null} = ikona materiału, np. przedmiot Nexo),
     * liczba sztuk ({@code null} przy 1 sztuce) i kolor tła slotu.
     */
    public record Cell(Material material, @Nullable String iconKey, @Nullable String count, TextColor background) {
    }

    /** Kolory elementów okna z menus/roll.yml. */
    public record Colors(TextColor strip, TextColor marker, TextColor panel, TextColor count) {
    }

    private record Element(int x, Component component, int advance) {
    }

    /** Zapas szerokości pola tekstu okna, żeby linia nigdy nie zawinęła się przez zaokrąglenia klienta. */
    private static final int BODY_MARGIN = 24;
    private static final int MAX_BODY_WIDTH = 1024;
    private static final Key DEFAULT_FONT = Key.key("minecraft", "default");

    private final Atlases atlases;
    private final int scale;
    private final int width;
    private final List<List<Element>> lines = new ArrayList<>();

    public RollCanvas(Atlases atlases, int width) {
        this.atlases = atlases;
        this.scale = atlases.scale();
        this.width = width;
    }

    /**
     * Tekstury okna w skali {@code scale}; tekstury Minecrafta (pasek, wskaźnik, końcówki, ramka) są czytane z jara.
     *
     * @param opacityTop    krycie tła rzadkości u góry slotu, 0-100 %
     * @param opacityBottom krycie tła rzadkości u dołu slotu, 0-100 %
     */
    public static List<DialogAtlas.Spec> textureSpecs(ClassLoader loader, int scale, int opacityTop, int opacityBottom) {
        return RollTextures.specs(loader, scale, opacityTop, opacityBottom);
    }

    /** Szerokość paska z {@code visible} slotami i końcówkami (zachodzącymi na brzegi paska). */
    public static int stripWidth(int visible, int scale) {
        return (2 * (RollLayout.PANEL_WIDTH - RollLayout.PANEL_OVERLAP) + visible * RollLayout.PITCH) * scale;
    }

    /** Odstęp slotów paska w skali 1 (przesunięcie paska liczone jest w tej skali). */
    public static int pitch() {
        return RollLayout.PITCH;
    }

    /** Czy rysunek o szerokości {@code width} mieści się w polu tekstu okna (max 1024 px) bez zawijania. */
    public static boolean fits(int width) {
        return width + BODY_MARGIN <= MAX_BODY_WIDTH;
    }

    /** Szerokość pola tekstu okna dla rysunku o szerokości {@code width}. */
    public static int bodyWidth(int width) {
        return Math.min(MAX_BODY_WIDTH, width + BODY_MARGIN);
    }

    /** Pusta treść o wysokości około {@code pixels} px (pełne linie tekstu) - odstęp od góry okna. */
    public static Component blank(Atlases atlases, int pixels) {
        int count = Math.max(1, Math.round(pixels / (float) DialogAtlas.LINE));
        TextComponent.Builder result = Component.text();
        for (int i = 0; i < count; i++) {
            if (i > 0) result.append(Component.newline());
            result.append(Component.text(atlases.dialog().spaces(1)).font(atlases.dialog().font()));
        }
        return result.build();
    }

    public int width() {
        return width;
    }

    /** Wysokość rzędu paska w liniach tekstu. */
    public int rowLines() {
        return lines(RollLayout.ROW_LINES * DialogAtlas.LINE);
    }

    public int frameLines() {
        return lines(RollLayout.FRAME_HEIGHT);
    }

    public int frameWidth() {
        return RollLayout.FRAME * scale;
    }

    /** Najszersza nazwa pod ramką przy kilku ramkach obok siebie. */
    public int frameNameMaxWidth() {
        return RollLayout.NAME_MAX_WIDTH * scale;
    }

    // ------------------------------------------------------------------ pasek

    /**
     * Rząd paska: komórki paska szybkiego wyboru z tłem rzadkości i ikonami przesunięte o {@code scroll} px,
     * końcówki na brzegach i wskaźnik na środku.
     *
     * @param cells  nagrody paska; nagroda {@code i} stoi pod wskaźnikiem przy {@code scroll = (i - first) * pitch()}
     * @param first  indeks nagrody, która stoi pod wskaźnikiem przy {@code scroll = 0}
     * @param scroll przesunięcie paska w skali 1 (tak jak {@link #pitch()})
     */
    public void strip(int line, int visible, List<Cell> cells, int first, int scroll, Colors colors) {
        ensure(line + rowLines());
        int pitch = px(RollLayout.PITCH);
        int cellWidth = px(RollLayout.CELL_WIDTH);
        int shift = px(scroll);
        int center = width / 2;

        int firstVisible = Math.floorDiv(shift - center, pitch) - 1;
        int lastVisible = Math.floorDiv(shift + center, pitch) + 1;
        for (int k = firstVisible; k <= lastVisible; k++) {
            int index = first + k;
            if (index < 0 || index >= cells.size()) continue;
            // Komórka przesuwa się razem z przedmiotem; środek ikony nagrody k=0 przy scroll=0 = środek rysunku
            int left = center + k * pitch - shift - px(RollLayout.CELL_CENTER);
            // Komórka wychodząca za widoczną część końcówki (jej przezroczysty margines) pominięta: wystawałaby
            // z zewnętrznej strony; sąsiednia komórka i końcówka i tak zakrywają to miejsce
            int margin = px(RollLayout.PANEL_MARGIN);
            if (left < margin || left + cellWidth > width - margin) continue;
            Cell cell = cells.get(index);
            // Komórka paska, w slocie półprzezroczyste tło w kolorze rzadkości, na nim przedmiot
            sprite(line, left, RollTextures.CELL, colors.strip());
            sprite(line, left + px(RollLayout.SLOT_INSIDE_X), RollTextures.RARITY, cell.background());
            int iconLeft = left + px(RollLayout.ICON_INSET);
            icon(line, iconLeft, cell, false);
            // +1: po ostatniej cyfrze kursor ma 1 px odstępu, widoczna prawa krawędź cyfr = COUNT_RIGHT
            count(line, left + px(RollLayout.COUNT_RIGHT) + 1, cell.count(), false, colors.count());
        }

        int stripLeft = center - visible * pitch / 2;
        int overlap = px(RollLayout.PANEL_OVERLAP);
        sprite(line, stripLeft - px(RollLayout.PANEL_WIDTH) + overlap, RollTextures.PANEL, colors.panel());
        sprite(line, stripLeft + visible * pitch - overlap, RollTextures.PANEL, colors.panel());
        // Dziura wskaźnika leży dokładnie nad ikoną na środku rysunku
        sprite(line, center - px(RollLayout.ICON / 2 + RollLayout.MARKER_HOLE), RollTextures.MARKER, colors.marker());
    }

    // ------------------------------------------------------------------ ramki z wygraną

    /** Miejsce ramki: lewa krawędź i linia, w której zaczyna się ramka. */
    public record FramePlace(int left, int line) {
    }

    /** Szerokość rysunku mieszczącego {@code perRow} ramek obok siebie (z miejscem na nazwy). */
    public static int framesWidth(int perRow, int scale) {
        return perRow * RollLayout.FRAME_PITCH * scale;
    }

    /** Linie na jeden rząd ramek: ramka, nazwa pod nią i pusta linia odstępu. */
    public int frameRowLines() {
        return frameLines() + 2;
    }

    /**
     * Ramki z wygranymi obok siebie, po {@code perRow} w rzędzie (rzędy wyśrodkowane); każdy rząd zajmuje
     * {@link #frameRowLines()} linii. Rysunek musi być szeroki na co najmniej {@link #framesWidth} ramek.
     */
    public List<FramePlace> frames(int line, List<Cell> cells, Colors colors, int perRow) {
        int framePitch = px(RollLayout.FRAME_PITCH);
        int rowSize = Math.max(1, perRow);
        List<FramePlace> places = new ArrayList<>();
        for (int i = 0; i < cells.size(); i++) {
            int row = i / rowSize;
            int inRow = Math.min(rowSize, cells.size() - row * rowSize);
            int rowLine = line + row * frameRowLines();
            ensure(rowLine + frameLines());
            int start = (width - inRow * framePitch) / 2 + px(RollLayout.FRAME_MARGIN);
            int left = start + (i % rowSize) * framePitch;
            places.add(new FramePlace(left, rowLine));
            Cell cell = cells.get(i);
            // Wybrany slot paska w powiększeniu, w środku półprzezroczyste tło rzadkości, na nim przedmiot
            sprite(rowLine, left, RollTextures.FRAME, NamedTextColor.WHITE);
            sprite(rowLine, left + px(RollLayout.FRAME_INSIDE), RollTextures.RARITY_BIG, cell.background());
            icon(rowLine, left + px(RollLayout.BIG_ICON_INSET), cell, true);
            // +1: po ostatniej cyfrze kursor ma 1 px odstępu, widoczna prawa krawędź cyfr = BIG_COUNT_RIGHT
            count(rowLine, left + px(RollLayout.BIG_COUNT_RIGHT) + 1, cell.count(), true, colors.count());
        }
        return places;
    }

    // ------------------------------------------------------------------ tekst

    /** Tekst zwykłą czcionką, wyśrodkowany na {@code centerX}; {@code plain} służy do policzenia szerokości. */
    public void centeredText(int line, int centerX, Component text, String plain, boolean bold) {
        ensure(line + 1);
        int textWidth = textWidth(plain, bold);
        add(line, centerX - textWidth / 2, text.font(textFont()), textWidth);
    }

    /**
     * Tekst powiększoną czcionką nazwy ({@link NameFont}, {@code scale} > 1) albo zwykłą (1), wyśrodkowany na
     * {@code centerX}. Powiększone znaki zaczynają się na górze linii i zajmują {@link NameFont#lines} linii w dół.
     */
    public void centeredText(int line, int centerX, Component text, int textWidth, int scale) {
        ensure(line + (scale <= 1 ? 1 : NameFont.lines(scale)));
        Key font = scale <= 1 ? textFont() : atlases.icons().nameFont();
        add(line, centerX - textWidth / 2, text.font(font), textWidth);
    }

    /**
     * Czcionka tekstu zwykłej wielkości: własna czcionka paczki ze znakami z kopii ascii.png, więc tekst ma
     * dokładnie policzoną szerokość nawet przy czcionce Minecrafta podmienionej przez paczkę serwera.
     */
    private Key textFont() {
        return atlases.icons().ascii() != null ? atlases.icons().textFont() : DEFAULT_FONT;
    }

    /** Szerokość tekstu zwykłą czcionką Minecrafta (przybliżona dla znaków spoza ASCII). */
    public int textWidth(String plain, boolean bold) {
        return atlases.icons().textWidth(plain, 1, bold);
    }

    /** Szerokość tekstu czcionką powiększoną {@code scale} razy. */
    public int textWidth(String plain, int scale, boolean bold) {
        return atlases.icons().textWidth(plain, Math.max(1, scale), bold);
    }

    // ------------------------------------------------------------------ składanie

    /** Gotowa treść okna: linie oddzielone nową linią, każda dopełniona do szerokości rysunku. */
    public Component build() {
        TextComponent.Builder result = Component.text();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) result.append(Component.newline());
            TextComponent.Builder line = Component.text();
            int cursor = 0;
            for (Element element : lines.get(i)) {
                appendSpaces(line, element.x() - cursor);
                line.append(element.component());
                cursor = element.x() + element.advance();
            }
            appendSpaces(line, width - cursor);
            result.append(line.build());
        }
        return result.build();
    }

    // ------------------------------------------------------------------ pomocnicze

    private int px(int value) {
        return value * scale;
    }

    /** Ile linii tekstu zajmuje element wysoki na {@code height} px w skali 1. */
    private int lines(int height) {
        return (px(height) + DialogAtlas.LINE - 1) / DialogAtlas.LINE;
    }

    private void sprite(int line, int x, String id, TextColor color) {
        DialogAtlas dialog = atlases.dialog();
        Component glyph = Component.text(dialog.glyph(id))
                .font(dialog.font())
                .color(color)
                .shadowColor(ShadowColor.none());
        add(line, x, glyph, dialog.sprite(id).advance());
    }

    private void icon(int line, int x, Cell cell, boolean big) {
        IconAtlas icons = atlases.icons();
        IconAtlas.Glyph glyph = icons.glyph(cell.iconKey(), cell.material());
        if (glyph == null) return;
        Component component = Component.text(Character.toString(glyph.codepoint()))
                .font(big ? icons.bigIconFont() : icons.iconFont())
                .color(NamedTextColor.WHITE)
                .shadowColor(ShadowColor.none());
        add(line, x, component, icons.advance(glyph, big));
    }

    /**
     * Liczba sztuk wyrównana do prawej krawędzi {@code right} (koniec przesunięcia kursora: widoczne cyfry kończą
     * się 1 px wcześniej); {@code null} = bez liczby.
     */
    private void count(int line, int right, @Nullable String text, boolean big, TextColor color) {
        IconAtlas icons = atlases.icons();
        if (text == null || text.isEmpty() || icons.ascii() == null) return;
        int textWidth = icons.countWidth(text, big);
        Component component = Component.text(text)
                .font(big ? icons.bigCountFont() : icons.countFont())
                .color(color);
        add(line, right - textWidth, component, textWidth);
    }

    private void add(int line, int x, Component component, int advance) {
        ensure(line + 1);
        lines.get(line).add(new Element(x, component, advance));
    }

    private void ensure(int lineCount) {
        while (lines.size() < lineCount) lines.add(new ArrayList<>());
    }

    private void appendSpaces(TextComponent.Builder line, int pixels) {
        if (pixels == 0) return;
        line.append(Component.text(atlases.dialog().spaces(pixels)).font(atlases.dialog().font()));
    }
}
