package pl.dcplugins.crates.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.kyori.adventure.key.Key;
import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Ikony przedmiotów i cyfry liczby sztuk w oknie ROLL jako znaki czcionek paczki.
 * <ul>
 *     <li>{@code <namespace>:icons} - ikona 16 px w slocie paska, {@code <namespace>:icons_big} - ta sama tekstura
 *     48 px w ramce z wygraną. Tekstury Minecrafta są wbudowane w plugin ({@value #RESOURCE_ROOT}), więc
 *     szerokość każdego znaku jest znana i elementy w linii nie rozjeżdżają się.</li>
 *     <li>{@code <namespace>:count} i {@code <namespace>:count_big} - znaki ASCII z czcionki Minecrafta
 *     (font/ascii.png) przesunięte w dół, do prawego dolnego rogu slotu i ramki.</li>
 * </ul>
 */
public final class IconAtlas {

    /** Folder tekstur w jarze: {@code item/<nazwa>.png}, {@code block/<nazwa>.png}, {@code font/ascii.png}. */
    public static final String RESOURCE_ROOT = "vanilla-textures/";
    public static final String ICON_FOLDER = "font/icons/";
    /** Ikony 3D bloków (z modeli) w folderze ikon: {@code font/icons/model/<przedmiot>.png}. */
    private static final String MODEL_ICON_FOLDER = "model/";
    private static final String BIG_ICON_FOLDER = "big/";
    /** Ikony spoza Minecrafta (przedmioty Nexo): {@code font/icons/extra/<namespace>/<ścieżka>.png}. */
    private static final String EXTRA_ICON_FOLDER = "extra/";
    private static final String EXTRA_MODEL_FOLDER = "extra-model/";
    public static final String ASCII_FILE = "font/count/ascii.png";

    private static final String ASCII_RESOURCE = "font/ascii.png";
    private static final int FIRST_CODEPOINT = 0xF0000;
    private static final String LEGACY_PREFIX = "LEGACY_";
    /** Siatka znaków font/ascii.png: 16x16 komórek. */
    private static final int ASCII_GRID = 16;
    private static final int ASCII_FIRST_ROW = 2;
    private static final int ASCII_LAST_ROW = 7;
    private static final int ASCII_DELETE = 0x7F;
    private static final int SPACE_ADVANCE = 4;
    /** Szerokość znaku spoza font/ascii.png (np. polskie litery) - przybliżenie dla czcionki Minecrafta. */
    private static final int OTHER_ADVANCE = 6;
    private static final int DEFAULT_TEXT_HEIGHT = 8;
    /** Wiersze komórki ascii.png zajęte przez cyfry (ostatni, 8., jest pusty). */
    private static final int DIGIT_ROWS = 7;

    /** Obraz ikony zapisany od razu jako PNG (setki ikon w pamięci): wysokość i szerokość widocznej części w px. */
    public record Image(byte[] png, int height, int visible) {

        static Image of(BufferedImage image) throws IOException {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return new Image(out.toByteArray(), image.getHeight(), DialogAtlas.visibleWidth(image));
        }
    }

    /**
     * Tekstura jako znak: {@code path} np. {@code item/diamond}. {@code big} = osobny, ostrzejszy obraz do ramki
     * wygranej (ikony 3D bloków), {@code null} = w ramce ten sam obraz co w slocie (płaskie 16 px skalują się równo).
     */
    public record Glyph(String path, int codepoint, Image small, @Nullable Image big) {

        Image image(boolean big) {
            return big && this.big != null ? this.big : small;
        }
    }

    /**
     * Ikona spoza tekstur Minecrafta: {@code texture} = klucz tekstury (przedmioty z tą samą teksturą dzielą
     * jeden znak), {@code image} = obraz (kwadrat dowolnej rozdzielczości). Bez obrazu {@code texture} to ID
     * modelu 3D z paczki ({@code modelAssets} w {@link #build}), rysowanego jak ikona bloku.
     */
    public record ExtraIcon(String texture, @Nullable BufferedImage image) {

        public static ExtraIcon model(String modelId) {
            return new ExtraIcon(modelId, null);
        }
    }

    private final String namespace;
    private final int scale;
    /** Powiększenie liczby sztuk w ramce wygranej względem zwykłego tekstu ({@code frame-count-scale}). */
    private final double frameCountScale;
    /** Powiększenie liczby sztuk w slocie paska względem zwykłego tekstu ({@code strip-count-scale}). */
    private final double stripCountScale;
    private final Map<Material, Glyph> byMaterial;
    private final Map<String, Glyph> byPath;
    private final Map<String, Glyph> byKey;
    private final @Nullable BufferedImage ascii;
    private final int[] asciiWidth;

    private IconAtlas(String namespace, int scale, CountScales counts, Map<Material, Glyph> byMaterial,
                      Map<String, Glyph> byPath, Map<String, Glyph> byKey, @Nullable BufferedImage ascii) {
        this.namespace = namespace;
        this.scale = scale;
        this.frameCountScale = counts.frame();
        this.stripCountScale = counts.strip();
        this.byMaterial = byMaterial;
        this.byPath = byPath;
        this.byKey = byKey;
        this.ascii = ascii;
        this.asciiWidth = asciiWidths(ascii);
    }

    /** Pusty atlas (przed zbudowaniem paczki): brak ikon. */
    public static IconAtlas empty(String namespace, int scale, CountScales counts) {
        return new IconAtlas(namespace, scale, counts, Map.of(), Map.of(), Map.of(), null);
    }

    /** Powiększenie liczby sztuk względem zwykłego tekstu: w slocie paska i w ramce wygranej. */
    public record CountScales(double strip, double frame) {
    }

    /**
     * @param texturePath ścieżka tekstury przedmiotu ({@code item/...} lub {@code block/...}) z icons.yml
     * @param blockModelDetail bloki jako ikony 3D z modeli Minecrafta (jak w ekwipunku): pikseli obrazu na piksel
     *                         GUI; 0 = płaskie tekstury
     * @param scale       powiększenie okna: ikony i cyfry w czcionkach są {@code scale} razy większe
     * @param counts      powiększenie liczby sztuk w slocie paska i w ramce wygranej względem zwykłego tekstu
     * @param modelAssets folder {@code assets} paczki z modelami 3D ikon dodatkowych (np. Nexo) albo {@code null}
     */
    public static IconAtlas build(String namespace, Function<Material, String> texturePath, int blockModelDetail,
                                  ClassLoader loader, int scale, CountScales counts, Map<String, ExtraIcon> extraIcons,
                                  @Nullable Path modelAssets) throws IOException {
        Map<Material, Glyph> byMaterial = new EnumMap<>(Material.class);
        Map<String, Glyph> byPath = new LinkedHashMap<>();
        Map<String, Glyph> byKey = new HashMap<>();
        Set<String> missing = new HashSet<>();
        BlockIconRenderer renderer = blockModelDetail > 0 ? new BlockIconRenderer(loader) : null;
        int codepoint = FIRST_CODEPOINT;
        for (Material material : Material.values()) {
            if (material.name().startsWith(LEGACY_PREFIX) || !material.isItem() || material.isAir()) continue;
            if (renderer != null && material.isBlock()) {
                String item = material.name().toLowerCase(Locale.ROOT);
                BufferedImage model = renderer.render(item, RollLayout.ICON * scale * blockModelDetail);
                if (model != null) {
                    // Duża wersja renderowana osobno w wysokiej rozdzielczości: rozciągnięta mała byłaby rozmyta
                    BufferedImage bigModel = renderer.render(item, RollLayout.BIG_ICON * scale * blockModelDetail);
                    String modelPath = MODEL_ICON_FOLDER + item;
                    Glyph glyph = new Glyph(modelPath, codepoint++, Image.of(model),
                            bigModel != null ? Image.of(bigModel) : null);
                    byPath.put(modelPath, glyph);
                    byMaterial.put(material, glyph);
                    continue;
                }
            }
            String path = texturePath.apply(material);
            int colon = path.indexOf(':');
            if (colon >= 0) {
                if (!path.substring(0, colon).equals(Key.MINECRAFT_NAMESPACE)) continue;
                path = path.substring(colon + 1);
            }
            Glyph glyph = byPath.get(path);
            if (glyph == null && !missing.contains(path)) {
                BufferedImage image = loadIcon(loader, path);
                if (image == null) {
                    missing.add(path);
                    continue;
                }
                glyph = new Glyph(path, codepoint++, Image.of(image), null);
                byPath.put(path, glyph);
            }
            if (glyph != null) byMaterial.put(material, glyph);
        }
        // Ikony spoza Minecrafta (np. przedmioty Nexo); ta sama tekstura / ten sam model = jeden znak
        BlockIconRenderer modelRenderer = modelAssets != null ? new BlockIconRenderer(loader, modelAssets) : null;
        int modelDetail = Math.max(1, blockModelDetail);
        for (Map.Entry<String, ExtraIcon> entry : extraIcons.entrySet()) {
            ExtraIcon icon = entry.getValue();
            String path = (icon.image() != null ? EXTRA_ICON_FOLDER : EXTRA_MODEL_FOLDER) + safePath(icon.texture());
            Glyph glyph = byPath.get(path);
            if (glyph == null && !missing.contains(path)) {
                glyph = extraGlyph(icon, path, codepoint, modelRenderer, scale * modelDetail);
                if (glyph == null) {
                    missing.add(path);
                    continue;
                }
                codepoint++;
                byPath.put(path, glyph);
            }
            if (glyph != null) byKey.put(entry.getKey(), glyph);
        }
        return new IconAtlas(namespace, scale, counts, Collections.unmodifiableMap(byMaterial),
                Collections.unmodifiableMap(byPath), Collections.unmodifiableMap(byKey),
                loadImage(loader, ASCII_RESOURCE));
    }

    /** Znak ikony dodatkowej: gotowy obraz albo model 3D (mała i duża wersja); {@code null}, gdy model się nie narysował. */
    private static @Nullable Glyph extraGlyph(ExtraIcon icon, String path, int codepoint,
                                              @Nullable BlockIconRenderer renderer, int pixelsPerGuiPixel) throws IOException {
        if (icon.image() != null) return new Glyph(path, codepoint, Image.of(icon.image()), null);
        if (renderer == null) return null;
        BufferedImage model = renderer.renderModel(icon.texture(), RollLayout.ICON * pixelsPerGuiPixel);
        if (model == null) return null;
        BufferedImage bigModel = renderer.renderModel(icon.texture(), RollLayout.BIG_ICON * pixelsPerGuiPixel);
        return new Glyph(path, codepoint, Image.of(model), bigModel != null ? Image.of(bigModel) : null);
    }

    /** Ścieżka pliku w paczce: tylko znaki dozwolone w ścieżkach zasobów Minecrafta. */
    private static String safePath(String texture) {
        return texture.toLowerCase(Locale.ROOT).replace(':', '/').replaceAll("[^a-z0-9_./-]", "_");
    }

    /**
     * Przesunięcie kursora po ikonie, tak jak liczy je klient: widoczna szerokość obrazu przeskalowana do wysokości
     * znaku w czcionce, zaokrąglona, + 1.
     */
    public int advance(Glyph glyph, boolean big) {
        int height = (big ? RollLayout.BIG_ICON : RollLayout.ICON) * scale;
        Image image = glyph.image(big);
        return (int) (0.5f + image.visible() * (float) height / image.height()) + 1;
    }

    /**
     * Wysokość znaków liczby sztuk w px okna względem zwykłego tekstu: w slocie paska {@code strip-count-scale},
     * w ramce wygranej {@code frame-count-scale}.
     */
    public int countHeight(boolean big) {
        return Math.max(1, (int) Math.round(DEFAULT_TEXT_HEIGHT * (big ? frameCountScale : stripCountScale) * scale));
    }

    /** Szerokość liczby sztuk w px okna, tak jak liczy ją klient (także przy ułamkowym powiększeniu). */
    public int countWidth(String text, boolean big) {
        double textScale = countHeight(big) / (double) DEFAULT_TEXT_HEIGHT;
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int glyph = c < asciiWidth.length && asciiWidth[c] > 0 ? asciiWidth[c] - 1 : OTHER_ADVANCE - 1;
            width += (int) (0.5 + glyph * textScale) + 1;
        }
        return width;
    }

    public Key iconFont() {
        return Key.key(namespace, "icons");
    }

    public Key bigIconFont() {
        return Key.key(namespace, "icons_big");
    }

    public Key countFont() {
        return Key.key(namespace, "count");
    }

    public Key bigCountFont() {
        return Key.key(namespace, "count_big");
    }

    /** Powiększona czcionka nazwy nagrody nad paskiem ROLL ({@link NameFont}). */
    public Key nameFont() {
        return Key.key(namespace, "reward_name");
    }

    /** Znak ikony albo {@code null}, gdy plugin nie ma tekstury tego przedmiotu. */
    public @Nullable Glyph glyph(Material material) {
        return byMaterial.get(material);
    }

    /** Znak ikony spoza Minecrafta (np. {@code nexo:<id>}) albo, gdy go nie ma, ikona materiału. */
    public @Nullable Glyph glyph(@Nullable String key, Material material) {
        Glyph glyph = key != null ? byKey.get(key) : null;
        return glyph != null ? glyph : byMaterial.get(material);
    }

    public Collection<Glyph> glyphs() {
        return byPath.values();
    }

    public @Nullable BufferedImage ascii() {
        return ascii;
    }

    /** Szerokość tekstu czcionką Minecrafta (font/ascii.png) w px; {@code scale} 2 = duże cyfry. */
    public int textWidth(String text, int scale, boolean bold) {
        int width = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == ' ') {
                width += SPACE_ADVANCE * scale;
            } else if (c < asciiWidth.length && asciiWidth[c] > 0) {
                width += (asciiWidth[c] - 1) * scale + 1;
            } else {
                width += (OTHER_ADVANCE - 1) * scale + 1;
            }
            if (bold) width += 1;
        }
        return width;
    }

    /** Plik ikony w paczce; duża wersja (jeśli jest) w podfolderze {@code big/}. */
    public static String iconFile(Glyph glyph, boolean big) {
        return ICON_FOLDER + (big && glyph.big() != null ? BIG_ICON_FOLDER : "") + glyph.path() + ".png";
    }

    public JsonObject iconFontJson(boolean big) {
        JsonArray providers = new JsonArray();
        int height = (big ? RollLayout.BIG_ICON : RollLayout.ICON) * scale;
        int offset = (big ? RollLayout.BIG_ICON_INSET : RollLayout.ICON_OFFSET) * scale;
        for (Glyph glyph : byPath.values()) {
            providers.add(FontJson.bitmap(namespace + ":" + iconFile(glyph, big), height,
                    DialogAtlas.LINE_TOP_ASCENT - offset, Character.toString(glyph.codepoint())));
        }
        return FontJson.root(providers);
    }

    /** Czcionka cyfr: font/ascii.png z przesunięciem w dół; tylko drukowalne znaki ASCII. */
    public JsonObject countFontJson(boolean big) {
        int height = countHeight(big);
        // Dolna krawędź cyfr (7 z 8 wierszy komórki znaku) w rogu wnętrza slotu / ramki, niezależnie od wielkości
        int bottom = big ? RollLayout.BIG_COUNT_BOTTOM : RollLayout.COUNT_BOTTOM;
        int offset = bottom * scale - Math.round(height * DIGIT_ROWS / (float) DEFAULT_TEXT_HEIGHT);
        JsonArray providers = new JsonArray();
        providers.add(FontJson.bitmap(namespace + ":" + ASCII_FILE, height, DialogAtlas.LINE_TOP_ASCENT - offset,
                asciiRows(true)));
        return FontJson.root(providers);
    }

    /** Czcionka nazw nagród zwykłej wielkości w rysunku okna ROLL ({@link NameFont} w skali 1). */
    public Key textFont() {
        return Key.key(namespace, "reward_text");
    }

    /**
     * Znaki ASCII nazw nagród z kopii font/ascii.png w paczce pluginu, {@code textScale} razy większe. Szerokości
     * znaków są wtedy dokładnie takie, jak liczy {@link #textWidth} - także gdy paczka serwera podmienia czcionkę
     * Minecrafta. Spacja zostaje z dostawcy odstępów czcionki; {@code null} = brak kopii ascii.png.
     */
    public @Nullable JsonObject nameAsciiProvider(int textScale) {
        if (ascii == null) return null;
        return FontJson.bitmap(namespace + ":" + ASCII_FILE, DEFAULT_TEXT_HEIGHT * textScale,
                DialogAtlas.LINE_TOP_ASCENT, asciiRows(false));
    }

    /** Wiersze siatki font/ascii.png: drukowalne znaki ASCII, reszta pusta; {@code withSpace} = ze spacją. */
    private static String[] asciiRows(boolean withSpace) {
        String[] rows = new String[ASCII_GRID];
        for (int row = 0; row < ASCII_GRID; row++) {
            StringBuilder chars = new StringBuilder();
            for (int column = 0; column < ASCII_GRID; column++) {
                int c = row * ASCII_GRID + column;
                boolean printable = row >= ASCII_FIRST_ROW && row <= ASCII_LAST_ROW && c != ASCII_DELETE
                        && (withSpace || c != ' ');
                chars.append(printable ? (char) c : '\u0000');
            }
            rows[row] = chars.toString();
        }
        return rows;
    }

    /** Szerokość widocznej części każdej komórki font/ascii.png + 1 (0 = brak znaku). */
    private static int[] asciiWidths(@Nullable BufferedImage ascii) {
        int[] widths = new int[ASCII_GRID * ASCII_GRID];
        if (ascii == null) return widths;
        int cell = ascii.getWidth() / ASCII_GRID;
        for (int c = 0; c < widths.length; c++) {
            int cellX = (c % ASCII_GRID) * cell;
            int cellY = (c / ASCII_GRID) * cell;
            int visible = 0;
            for (int x = cell - 1; x >= 0 && visible == 0; x--) {
                for (int y = 0; y < cell; y++) {
                    if ((ascii.getRGB(cellX + x, cellY + y) >>> 24) != 0) {
                        visible = x + 1;
                        break;
                    }
                }
            }
            // Skala 8 px komórki do 8 px wysokości znaku = 1
            widths[c] = visible == 0 ? 0 : visible * DEFAULT_TEXT_HEIGHT / cell + 1;
        }
        return widths;
    }

    /** Tekstura jako kwadrat 16 px; animowana (wyższa niż szeroka) - pierwsza klatka. */
    private static @Nullable BufferedImage loadIcon(ClassLoader loader, String path) throws IOException {
        BufferedImage source = loadImage(loader, path + ".png");
        if (source == null || source.getWidth() == 0) return null;
        int frame = Math.min(source.getWidth(), source.getHeight());
        int size = RollLayout.ICON;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                image.setRGB(x, y, source.getRGB(x * frame / size, y * frame / size));
            }
        }
        return image;
    }

    private static @Nullable BufferedImage loadImage(ClassLoader loader, String path) throws IOException {
        try (InputStream in = loader.getResourceAsStream(RESOURCE_ROOT + path)) {
            return in == null ? null : ImageIO.read(in);
        }
    }
}
