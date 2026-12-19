package pl.dcplugins.crates.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.kyori.adventure.key.Key;

import java.awt.image.BufferedImage;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tekstury okna animacji ROLL jako znaki czcionki {@code <namespace>:dialog} oraz znaki odstępów.
 * <p>
 * Każdy obrazek ma jeden znak ze stałym przesunięciem w dół względem początku linii tekstu ({@code ascent}).
 * Odstępy ±1…512 px przesuwają kursor, żeby ustawić obrazek w dowolnym miejscu linii.
 */
public final class DialogAtlas {

    /** Wysokość linii tekstu w oknie dialogowym. */
    public static final int LINE = 9;
    /** Ascent, przy którym górna krawędź znaku pokrywa się z górną krawędzią linii. */
    public static final int LINE_TOP_ASCENT = 7;
    public static final String TEXTURE_FOLDER = "font/dialog/";

    private static final String FONT_NAME = "dialog";
    private static final int[] SPACE_SIZES = {512, 256, 128, 64, 32, 16, 8, 4, 2, 1};
    private static final int FIRST_SPRITE_CODEPOINT = 0xE000;
    private static final int NEGATIVE_SPACE_FIRST = 0xF000;
    private static final int POSITIVE_SPACE_FIRST = NEGATIVE_SPACE_FIRST + SPACE_SIZES.length;

    /** Obrazek do atlasu: {@code offset} = ile px poniżej początku linii leży jego górna krawędź. */
    public record Spec(String id, BufferedImage image, int offset) {
    }

    /** @param advance przesunięcie kursora po znaku, tak jak w kliencie: ostatnia nieprzezroczysta kolumna + 1 */
    public record Sprite(String id, BufferedImage image, int offset, int advance, int codepoint) {
    }

    private final String namespace;
    private final Map<String, Sprite> sprites;

    private DialogAtlas(String namespace, Map<String, Sprite> sprites) {
        this.namespace = namespace;
        this.sprites = sprites;
    }

    public static DialogAtlas build(String namespace, List<Spec> specs) {
        Map<String, Sprite> sprites = new LinkedHashMap<>();
        int codepoint = FIRST_SPRITE_CODEPOINT;
        for (Spec spec : specs) {
            sprites.put(spec.id(), new Sprite(spec.id(), spec.image(), spec.offset(),
                    visibleWidth(spec.image()) + 1, codepoint++));
        }
        return new DialogAtlas(namespace, Collections.unmodifiableMap(sprites));
    }

    public String namespace() {
        return namespace;
    }

    public Key font() {
        return Key.key(namespace, FONT_NAME);
    }

    public Collection<Sprite> sprites() {
        return sprites.values();
    }

    public Sprite sprite(String id) {
        Sprite sprite = sprites.get(id);
        if (sprite == null) throw new IllegalArgumentException("Unknown dialog sprite: " + id);
        return sprite;
    }

    public String glyph(String id) {
        return Character.toString(sprite(id).codepoint());
    }

    /** Znaki odstępu przesuwające kursor o {@code pixels} (ujemne = w lewo). */
    public String spaces(int pixels) {
        StringBuilder result = new StringBuilder();
        int remaining = Math.abs(pixels);
        int first = pixels < 0 ? NEGATIVE_SPACE_FIRST : POSITIVE_SPACE_FIRST;
        for (int i = 0; i < SPACE_SIZES.length; i++) {
            while (remaining >= SPACE_SIZES[i]) {
                result.append((char) (first + i));
                remaining -= SPACE_SIZES[i];
            }
        }
        return result.toString();
    }

    /** Definicja czcionki {@link #font()}: odstępy i po jednym znaku na obrazek. */
    public JsonObject fontJson() {
        JsonArray providers = new JsonArray();

        JsonObject space = new JsonObject();
        space.addProperty("type", "space");
        JsonObject advances = new JsonObject();
        for (int i = 0; i < SPACE_SIZES.length; i++) {
            advances.addProperty(Character.toString(NEGATIVE_SPACE_FIRST + i), -SPACE_SIZES[i]);
            advances.addProperty(Character.toString(POSITIVE_SPACE_FIRST + i), SPACE_SIZES[i]);
        }
        space.add("advances", advances);
        providers.add(space);

        for (Sprite sprite : sprites.values()) {
            providers.add(FontJson.bitmap(namespace + ":" + TEXTURE_FOLDER + sprite.id() + ".png",
                    sprite.image().getHeight(), LINE_TOP_ASCENT - sprite.offset(),
                    Character.toString(sprite.codepoint())));
        }
        JsonObject root = new JsonObject();
        root.add("providers", providers);
        return root;
    }

    /** Tak jak klient: indeks ostatniej kolumny z niezerową alfą + 1. */
    static int visibleWidth(BufferedImage image) {
        for (int x = image.getWidth() - 1; x >= 0; x--) {
            for (int y = 0; y < image.getHeight(); y++) {
                if ((image.getRGB(x, y) >>> 24) != 0) return x + 1;
            }
        }
        return 0;
    }
}
