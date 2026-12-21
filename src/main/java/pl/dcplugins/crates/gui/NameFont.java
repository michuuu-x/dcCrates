package pl.dcplugins.crates.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * Powiększona czcionka Minecrafta na nazwę nagrody nad paskiem ROLL: te same tekstury znaków co zwykły tekst
 * (font/ascii.png, accented.png, nonlatin_european.png - z polskimi literami), tylko wyższe. Tekstury bierze
 * klient z własnych zasobów, paczka dostaje tylko definicję czcionki.
 * <p>
 * Definicje dostawców są czytane z vanilla czcionki wbudowanej w jar ({@value #FONT_ROOT}), więc zestaw znaków
 * zawsze odpowiada wersji gry. Górna krawędź zwykłych liter leży na górze linii tekstu - powiększona nazwa
 * zajmuje {@link #lines(int)} linii w dół.
 */
public final class NameFont {

    private static final String FONT_ROOT = "vanilla-fonts/";
    private static final String DEFAULT_FONT = FONT_ROOT + "default.json";
    private static final String SPACE_FONT = FONT_ROOT + "space.json";
    /** Wysokość znaku bitmapy, gdy definicja jej nie podaje (jak w kliencie). */
    private static final int DEFAULT_HEIGHT = 8;

    private NameFont() {
    }

    /** Ile linii tekstu zajmuje nazwa w powiększeniu {@code scale} (znaki 8 px wysokości na linię 9 px). */
    public static int lines(int scale) {
        return Math.max(1, (DEFAULT_HEIGHT * scale + DialogAtlas.LINE - 1) / DialogAtlas.LINE);
    }

    /**
     * Definicja czcionki: dostawcy bitmap i odstępów vanilla, wysokość i odstępy × {@code scale}.
     *
     * @param ascii dostawca znaków ASCII z kopii ascii.png w paczce pluginu, stawiany przed vanilla (wygrywa
     *              z nimi), żeby szerokość nazwy nie zależała od czcionki podmienionej przez paczkę serwera;
     *              {@code null} = same znaki vanilla
     */
    public static JsonObject json(ClassLoader loader, int scale, @Nullable JsonObject ascii) throws IOException {
        JsonArray providers = new JsonArray();
        for (JsonElement element : providers(loader, SPACE_FONT)) {
            JsonObject provider = element.getAsJsonObject();
            if ("space".equals(provider.get("type").getAsString())) providers.add(scaledSpace(provider, scale));
        }
        if (ascii != null) providers.add(ascii);
        for (JsonElement element : providers(loader, DEFAULT_FONT)) {
            JsonObject provider = element.getAsJsonObject();
            if ("bitmap".equals(provider.get("type").getAsString())) providers.add(scaledBitmap(provider, scale));
        }
        return FontJson.root(providers);
    }

    private static JsonObject scaledBitmap(JsonObject source, int scale) {
        JsonObject provider = source.deepCopy();
        int height = source.has("height") ? source.get("height").getAsInt() : DEFAULT_HEIGHT;
        int ascent = source.get("ascent").getAsInt();
        provider.addProperty("height", height * scale);
        // Część znaku nad górą linii (np. akcenty) rośnie razem ze znakiem, góra liter zostaje na górze linii
        provider.addProperty("ascent", DialogAtlas.LINE_TOP_ASCENT + (ascent - DialogAtlas.LINE_TOP_ASCENT) * scale);
        return provider;
    }

    private static JsonObject scaledSpace(JsonObject source, int scale) {
        JsonObject provider = source.deepCopy();
        JsonObject advances = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : source.getAsJsonObject("advances").entrySet()) {
            advances.addProperty(entry.getKey(), entry.getValue().getAsFloat() * scale);
        }
        provider.add("advances", advances);
        return provider;
    }

    private static JsonArray providers(ClassLoader loader, String resource) throws IOException {
        try (InputStream in = loader.getResourceAsStream(resource)) {
            if (in == null) throw new IOException("brak " + resource + " w jarze");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("providers");
        }
    }
}
