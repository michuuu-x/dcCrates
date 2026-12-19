package pl.dcplugins.crates.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** Wpisy definicji czcionki w paczce zasobów. */
final class FontJson {

    private FontJson() {
    }

    /** Dostawca "bitmap": obrazek jako znak(i); {@code rows} to kolejne wiersze siatki znaków obrazka. */
    static JsonObject bitmap(String file, int height, int ascent, String... rows) {
        JsonObject bitmap = new JsonObject();
        bitmap.addProperty("type", "bitmap");
        bitmap.addProperty("file", file);
        bitmap.addProperty("height", height);
        bitmap.addProperty("ascent", ascent);
        JsonArray chars = new JsonArray();
        for (String row : rows) chars.add(row);
        bitmap.add("chars", chars);
        return bitmap;
    }

    static JsonObject root(JsonArray providers) {
        JsonObject root = new JsonObject();
        root.add("providers", providers);
        return root;
    }
}
