package pl.dcplugins.crates.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Ikony bloków 3D jak w ekwipunku, rysowane z modeli Minecrafta wbudowanych w plugin ({@value #MODEL_ROOT}):
 * definicja przedmiotu ({@code items/<nazwa>.json}) wskazuje model, model (z rodzicami) daje prostopadłościany
 * ze ścianami i teksturami, a {@code display.gui} - obrót i skalę. Każda widoczna ściana jest rzutowana
 * prostokątnie na obraz, z buforem głębokości, cieniowaniem ścian i barwieniem (trawa, liście).
 * <p>
 * Przedmioty bez prostego modelu z prostopadłościanami (płaskie ikony, modele specjalne jak skrzynia, elementy
 * obrócone) dają {@code null} - wtedy zostaje płaska tekstura.
 * <p>
 * Z folderem {@code assets} paczki (np. Nexo) rysuje też własne modele z dowolnej przestrzeni nazw
 * ({@link #renderModel}), razem z obróconymi elementami; pliki z paczki mają pierwszeństwo przed wbudowanymi.
 */
final class BlockIconRenderer {

    static final String MODEL_ROOT = "vanilla-models/";

    private static final String NAMESPACE = "minecraft:";
    private static final float[] NO_ROTATION = {0, 0, 0};
    private static final float[] NO_SCALE = {1, 1, 1};
    private static final String GRASS_COLORMAP = "colormap/grass.png";
    private static final int MAX_PARENTS = 16;
    private static final int MAX_TEXTURE_REFERENCES = 8;
    /** Model 16 tekseli na blok; slot GUI ma 16 px. */
    private static final float TEXELS = 16f;
    private static final float[] DEFAULT_ROTATION = {30, 225, 0};
    private static final float[] DEFAULT_SCALE = {0.625f, 0.625f, 0.625f};
    /** Jasność ścian w GUI: góra, ściana z lewej, ściana z prawej. */
    private static final float SHADE_TOP = 1.0f;
    private static final float SHADE_LEFT = 0.8f;
    private static final float SHADE_RIGHT = 0.6f;
    private static final float DEPTH_EPSILON = 0.01f;

    private record Model(Map<String, String> textures, @Nullable JsonArray elements, @Nullable JsonObject gui) {
    }

    /** Ściana prostopadłościanu: narożnik (lewy górny róg tekstury), kierunki u i v, normalna. */
    private record Face(float[] origin, float[] u, float[] v, float[] normal) {
    }

    private final ClassLoader loader;
    private final @Nullable Path assets;
    private final Map<String, Model> models = new HashMap<>();
    private final Map<String, BufferedImage> textures = new HashMap<>();
    private final Map<String, Boolean> missingTextures = new HashMap<>();

    BlockIconRenderer(ClassLoader loader) {
        this(loader, null);
    }

    /** @param assets folder {@code assets} paczki z własnymi modelami i teksturami albo {@code null} */
    BlockIconRenderer(ClassLoader loader, @Nullable Path assets) {
        this.loader = loader;
        this.assets = assets != null ? assets.toAbsolutePath().normalize() : null;
    }

    /** Ikona 3D przedmiotu o nazwie {@code item} (np. {@code grass_block}) albo {@code null}. */
    @Nullable BufferedImage render(String item, int size) {
        try {
            JsonObject definition = readJson(NAMESPACE + item, "items");
            if (definition == null || !definition.has("model")) return null;
            JsonObject itemModel = definition.getAsJsonObject("model");
            if (!"minecraft:model".equals(string(itemModel, "type"))) return null;
            Model model = model(string(itemModel, "model"));
            if (model == null || model.elements() == null || model.elements().isEmpty()) return null;
            return draw(model, tints(itemModel), size, false);
        } catch (RuntimeException | IOException e) {
            return null;
        }
    }

    /**
     * Ikona 3D własnego modelu (np. {@code serwer:crates/crate_lvl1}) z obróconymi elementami; model bez
     * {@code display.gui} jest rysowany bez obrotu, jak w ekwipunku. {@code null}, gdy nie ma czego narysować.
     */
    @Nullable BufferedImage renderModel(String modelId, int size) {
        try {
            Model model = model(modelId);
            if (model == null || model.elements() == null || model.elements().isEmpty()) return null;
            return draw(model, List.of(), size, true);
        } catch (RuntimeException | IOException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ rysowanie

    private @Nullable BufferedImage draw(Model model, List<Integer> tints, int size, boolean custom) throws IOException {
        float[] rotation = vector(model.gui(), "rotation", custom ? NO_ROTATION : DEFAULT_ROTATION);
        float[] translation = vector(model.gui(), "translation", new float[3]);
        float[] scale = vector(model.gui(), "scale", custom ? NO_SCALE : DEFAULT_SCALE);

        int[] color = new int[size * size];
        float[] depth = new float[size * size];
        java.util.Arrays.fill(depth, Float.NEGATIVE_INFINITY);
        boolean drawn = false;

        for (JsonElement entry : model.elements()) {
            JsonObject element = entry.getAsJsonObject();
            JsonObject elementRotation = element.has("rotation") ? element.getAsJsonObject("rotation") : null;
            boolean rotated = elementRotation != null && angle(elementRotation) != 0;
            if (rotated && !custom) return null;
            float[] from = vector(element, "from", null);
            float[] to = vector(element, "to", null);
            if (from == null || to == null || !element.has("faces")) continue;
            boolean shade = !element.has("shade") || element.get("shade").getAsBoolean();
            JsonObject faces = element.getAsJsonObject("faces");
            for (String direction : faces.keySet()) {
                JsonObject faceJson = faces.getAsJsonObject(direction);
                Face face = face(direction, from, to);
                if (face == null) continue;
                if (rotated) face = rotateFace(face, elementRotation);
                BufferedImage texture = texture(model, string(faceJson, "texture"));
                if (texture == null) continue;
                float[] uv = faceJson.has("uv") ? vector(faceJson, "uv", null) : defaultUv(direction, from, to);
                int tint = faceJson.has("tintindex") ? tint(tints, faceJson.get("tintindex").getAsInt()) : 0xFFFFFF;
                int faceRotation = faceJson.has("rotation") ? faceJson.get("rotation").getAsInt() : 0;
                drawn |= drawFace(face, texture, uv, faceRotation, tint, shade, rotation, translation, scale, color, depth, size);
            }
        }
        if (!drawn) return null;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(0, 0, size, size, color, 0, size);
        return image;
    }

    private boolean drawFace(Face face, BufferedImage texture, float[] uv, int faceRotation, int tint, boolean shade,
                             float[] rotation, float[] translation, float[] scale, int[] color, float[] depth, int size) {
        float[] normal = rotate(face.normal(), rotation);
        if (normal[2] <= 1e-4f) return false; // ściana tyłem do patrzącego

        float[] o = project(face.origin(), rotation, translation, scale, size);
        float[] ou = project(add(face.origin(), face.u()), rotation, translation, scale, size);
        float[] ov = project(add(face.origin(), face.v()), rotation, translation, scale, size);
        float ax = ou[0] - o[0], ay = ou[1] - o[1], az = ou[2] - o[2];
        float bx = ov[0] - o[0], by = ov[1] - o[1], bz = ov[2] - o[2];
        float det = ax * by - ay * bx;
        if (Math.abs(det) < 1e-6f) return false;

        float light = !shade ? 1f : normal[1] > 0.5f ? SHADE_TOP : normal[0] < 0 ? SHADE_LEFT : SHADE_RIGHT;
        int minX = clampPixel(Math.min(Math.min(o[0], ou[0]), Math.min(ov[0], ou[0] + bx)), size);
        int maxX = clampPixel(Math.max(Math.max(o[0], ou[0]), Math.max(ov[0], ou[0] + bx)) + 1, size);
        int minY = clampPixel(Math.min(Math.min(o[1], ou[1]), Math.min(ov[1], ou[1] + by)), size);
        int maxY = clampPixel(Math.max(Math.max(o[1], ou[1]), Math.max(ov[1], ou[1] + by)) + 1, size);
        int frame = Math.min(texture.getWidth(), texture.getHeight()); // animowane: pierwsza klatka

        boolean drawn = false;
        for (int y = minY; y < maxY; y++) {
            for (int x = minX; x < maxX; x++) {
                float px = x + 0.5f - o[0];
                float py = y + 0.5f - o[1];
                float s = (px * by - py * bx) / det;
                float t = (ax * py - ay * px) / det;
                if (s < 0 || s >= 1 || t < 0 || t >= 1) continue;
                float z = o[2] + s * az + t * bz;
                int index = y * size + x;
                if (z < depth[index] - DEPTH_EPSILON) continue;

                float[] st = rotateUv(s, t, faceRotation);
                float tu = uv[0] + st[0] * (uv[2] - uv[0]);
                float tv = uv[1] + st[1] * (uv[3] - uv[1]);
                int tx = Math.clamp((int) Math.floor(tu / TEXELS * frame), 0, frame - 1);
                int ty = Math.clamp((int) Math.floor(tv / TEXELS * frame), 0, frame - 1);
                int texel = texture.getRGB(tx, ty);
                int alpha = texel >>> 24;
                if (alpha == 0) continue;

                int source = shadeColor(texel, tint, light);
                color[index] = alpha == 255 ? 0xFF000000 | source : blend(source, alpha, color[index]);
                depth[index] = Math.max(depth[index], z);
                drawn = true;
            }
        }
        return drawn;
    }

    /** Punkt modelu (teksele 0-16) na obraz: środek bloku w środku obrazu, oś y w dół, z = bliżej patrzącego. */
    private static float[] project(float[] point, float[] rotation, float[] translation, float[] scale, int size) {
        float[] p = {(point[0] - 8) * scale[0], (point[1] - 8) * scale[1], (point[2] - 8) * scale[2]};
        float[] r = rotate(p, rotation);
        float pixels = size / TEXELS;
        return new float[]{
                (8 + r[0] + translation[0]) * pixels,
                (8 - r[1] - translation[1]) * pixels,
                r[2] + translation[2]};
    }

    /** Obrót jak {@code display.rotation} w Minecrafcie: najpierw Z, potem Y, potem X (kąty w stopniach). */
    private static float[] rotate(float[] v, float[] degrees) {
        double x = v[0], y = v[1], z = v[2];
        double rz = Math.toRadians(degrees[2]), ry = Math.toRadians(degrees[1]), rx = Math.toRadians(degrees[0]);
        double x1 = x * Math.cos(rz) - y * Math.sin(rz);
        double y1 = x * Math.sin(rz) + y * Math.cos(rz);
        double x2 = x1 * Math.cos(ry) + z * Math.sin(ry);
        double z2 = -x1 * Math.sin(ry) + z * Math.cos(ry);
        double y3 = y1 * Math.cos(rx) - z2 * Math.sin(rx);
        double z3 = y1 * Math.sin(rx) + z2 * Math.cos(rx);
        return new float[]{(float) x2, (float) y3, (float) z3};
    }

    /** Ściana w kierunku {@code direction}: narożnik w lewym górnym rogu tekstury, u w prawo, v w dół. */
    private static @Nullable Face face(String direction, float[] f, float[] t) {
        float w = t[0] - f[0], h = t[1] - f[1], d = t[2] - f[2];
        return switch (direction) {
            case "up" -> new Face(new float[]{f[0], t[1], f[2]}, new float[]{w, 0, 0}, new float[]{0, 0, d}, new float[]{0, 1, 0});
            case "down" -> new Face(new float[]{f[0], f[1], t[2]}, new float[]{w, 0, 0}, new float[]{0, 0, -d}, new float[]{0, -1, 0});
            case "north" -> new Face(new float[]{t[0], t[1], f[2]}, new float[]{-w, 0, 0}, new float[]{0, -h, 0}, new float[]{0, 0, -1});
            case "south" -> new Face(new float[]{f[0], t[1], t[2]}, new float[]{w, 0, 0}, new float[]{0, -h, 0}, new float[]{0, 0, 1});
            case "east" -> new Face(new float[]{t[0], t[1], t[2]}, new float[]{0, 0, -d}, new float[]{0, -h, 0}, new float[]{1, 0, 0});
            case "west" -> new Face(new float[]{f[0], t[1], f[2]}, new float[]{0, 0, d}, new float[]{0, -h, 0}, new float[]{-1, 0, 0});
            default -> null;
        };
    }

    /** Ściana obróconego elementu ({@code rotation}: oś, kąt, środek obrotu, opcjonalne {@code rescale}). */
    private static Face rotateFace(Face face, JsonObject rotation) {
        String axis = rotation.has("axis") ? rotation.get("axis").getAsString() : "y";
        float angle = angle(rotation);
        float[] origin = vector(rotation, "origin", new float[]{8, 8, 8});
        boolean rescale = rotation.has("rescale") && rotation.get("rescale").getAsBoolean();
        float stretch = rescale ? (float) (1 / Math.cos(Math.toRadians(angle))) : 1f;
        float[] start = rotatePoint(face.origin(), axis, angle, origin, stretch);
        float[] endU = rotatePoint(add(face.origin(), face.u()), axis, angle, origin, stretch);
        float[] endV = rotatePoint(add(face.origin(), face.v()), axis, angle, origin, stretch);
        float[] normal = rotatePoint(face.normal(), axis, angle, new float[3], 1f);
        return new Face(start, subtract(endU, start), subtract(endV, start), normal);
    }

    /** Obrót punktu wokół {@code origin} o {@code degrees} na osi x/y/z (prawoskrętnie, jak w Minecrafcie). */
    private static float[] rotatePoint(float[] point, String axis, float degrees, float[] origin, float stretch) {
        double x = point[0] - origin[0], y = point[1] - origin[1], z = point[2] - origin[2];
        double sin = Math.sin(Math.toRadians(degrees)), cos = Math.cos(Math.toRadians(degrees));
        double rx, ry, rz;
        switch (axis) {
            case "x" -> {
                y *= stretch;
                z *= stretch;
                rx = x;
                ry = y * cos - z * sin;
                rz = y * sin + z * cos;
            }
            case "z" -> {
                x *= stretch;
                y *= stretch;
                rx = x * cos - y * sin;
                ry = x * sin + y * cos;
                rz = z;
            }
            default -> {
                x *= stretch;
                z *= stretch;
                rx = x * cos + z * sin;
                ry = y;
                rz = -x * sin + z * cos;
            }
        }
        return new float[]{(float) rx + origin[0], (float) ry + origin[1], (float) rz + origin[2]};
    }

    /** Domyślne UV ściany bez "uv" - jak w Minecrafcie, z położenia prostopadłościanu. */
    private static float[] defaultUv(String direction, float[] f, float[] t) {
        return switch (direction) {
            case "up" -> new float[]{f[0], f[2], t[0], t[2]};
            case "down" -> new float[]{f[0], 16 - t[2], t[0], 16 - f[2]};
            case "north" -> new float[]{16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]};
            case "south" -> new float[]{f[0], 16 - t[1], t[0], 16 - f[1]};
            case "west" -> new float[]{f[2], 16 - t[1], t[2], 16 - f[1]};
            default -> new float[]{16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]};
        };
    }

    /** Tekstura obrócona na ścianie o 90/180/270 stopni zgodnie z ruchem wskazówek zegara. */
    private static float[] rotateUv(float s, float t, int degrees) {
        return switch (Math.floorMod(degrees, 360)) {
            case 90 -> new float[]{t, 1 - s};
            case 180 -> new float[]{1 - s, 1 - t};
            case 270 -> new float[]{1 - t, s};
            default -> new float[]{s, t};
        };
    }

    private static int shadeColor(int texel, int tint, float light) {
        int r = (int) (((texel >> 16) & 0xFF) * ((tint >> 16) & 0xFF) / 255f * light);
        int g = (int) (((texel >> 8) & 0xFF) * ((tint >> 8) & 0xFF) / 255f * light);
        int b = (int) ((texel & 0xFF) * (tint & 0xFF) / 255f * light);
        return (r << 16) | (g << 8) | b;
    }

    /** Półprzezroczysty piksel (szkło) na tym, co już narysowane. */
    private static int blend(int source, int alpha, int target) {
        float a = alpha / 255f;
        float targetAlpha = (target >>> 24) / 255f;
        float outAlpha = a + targetAlpha * (1 - a);
        if (outAlpha <= 0) return 0;
        int r = channel(source >> 16, target >> 16, a, targetAlpha, outAlpha);
        int g = channel(source >> 8, target >> 8, a, targetAlpha, outAlpha);
        int b = channel(source, target, a, targetAlpha, outAlpha);
        return (Math.round(outAlpha * 255) << 24) | (r << 16) | (g << 8) | b;
    }

    private static int channel(int source, int target, float a, float targetAlpha, float outAlpha) {
        float value = ((source & 0xFF) * a + (target & 0xFF) * targetAlpha * (1 - a)) / outAlpha;
        return Math.clamp(Math.round(value), 0, 255);
    }

    private static int clampPixel(float value, int size) {
        return Math.clamp((int) Math.floor(value), 0, size);
    }

    private static float[] add(float[] a, float[] b) {
        return new float[]{a[0] + b[0], a[1] + b[1], a[2] + b[2]};
    }

    private static float[] subtract(float[] a, float[] b) {
        return new float[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    // ------------------------------------------------------------------ barwienie

    /** Kolory barwienia z definicji przedmiotu ({@code tints}), w kolejności {@code tintindex}. */
    private List<Integer> tints(JsonObject itemModel) throws IOException {
        List<Integer> result = new ArrayList<>();
        if (!itemModel.has("tints")) return result;
        for (JsonElement entry : itemModel.getAsJsonArray("tints")) {
            JsonObject tint = entry.getAsJsonObject();
            String type = string(tint, "type");
            Integer color = switch (type == null ? "" : type) {
                case "minecraft:constant" -> tint.has("value") ? tint.get("value").getAsInt() : null;
                case "minecraft:grass" -> colormap(GRASS_COLORMAP, tint);
                default -> tint.has("default") ? tint.get("default").getAsInt() : null;
            };
            result.add(color == null ? 0xFFFFFF : color & 0xFFFFFF);
        }
        return result;
    }

    private static int tint(List<Integer> tints, int index) {
        return index >= 0 && index < tints.size() ? tints.get(index) : 0xFFFFFF;
    }

    /** Kolor z mapy kolorów biomu dla temperatury i opadów, tak jak liczy go Minecraft. */
    private @Nullable Integer colormap(String file, JsonObject tint) throws IOException {
        BufferedImage map = image(file);
        if (map == null) return null;
        double temperature = Math.clamp(tint.has("temperature") ? tint.get("temperature").getAsDouble() : 0.5, 0, 1);
        double downfall = Math.clamp(tint.has("downfall") ? tint.get("downfall").getAsDouble() : 1.0, 0, 1) * temperature;
        int x = (int) ((1 - temperature) * (map.getWidth() - 1));
        int y = (int) ((1 - downfall) * (map.getHeight() - 1));
        return map.getRGB(x, y);
    }

    // ------------------------------------------------------------------ modele i tekstury

    /** Model z rodzicami: tekstury łączone (bliższe wygrywają), prostopadłościany i display.gui z najbliższego. */
    private @Nullable Model model(@Nullable String id) throws IOException {
        if (id == null) return null;
        String path = resourceId(id);
        if (models.containsKey(path)) return models.get(path);

        Map<String, String> textureMap = new HashMap<>();
        JsonArray elements = null;
        JsonObject gui = null;
        String current = path;
        for (int depth = 0; current != null && depth < MAX_PARENTS; depth++) {
            JsonObject json = readJson(current, "models");
            if (json == null) break;
            if (json.has("textures")) {
                JsonObject map = json.getAsJsonObject("textures");
                for (String key : map.keySet()) {
                    String sprite = sprite(map.get(key));
                    if (sprite != null) textureMap.putIfAbsent(key, sprite);
                }
            }
            if (elements == null && json.has("elements")) elements = json.getAsJsonArray("elements");
            if (gui == null && json.has("display") && json.getAsJsonObject("display").has("gui")) {
                gui = json.getAsJsonObject("display").getAsJsonObject("gui");
            }
            current = json.has("parent") ? resourceId(json.get("parent").getAsString()) : null;
        }
        Model model = new Model(textureMap, elements, gui);
        models.put(path, model);
        return model;
    }

    /** Tekstura ściany: {@code #klucz} rozwiązywany przez mapę tekstur modelu. */
    private @Nullable BufferedImage texture(Model model, @Nullable String reference) throws IOException {
        String value = reference;
        for (int i = 0; value != null && value.startsWith("#") && i < MAX_TEXTURE_REFERENCES; i++) {
            value = model.textures().get(value.substring(1));
        }
        if (value == null || value.startsWith("#")) return null;
        String id = resourceId(value);
        if (missingTextures.containsKey(id)) return null;
        BufferedImage image = textures.get(id);
        if (image == null) {
            image = textureImage(id);
            if (image == null) {
                missingTextures.put(id, true);
                return null;
            }
            textures.put(id, image);
        }
        return image;
    }

    /** Tekstura {@code namespace:ścieżka}: najpierw z paczki, dla {@code minecraft:} też z wbudowanych. */
    private @Nullable BufferedImage textureImage(String id) throws IOException {
        Path file = assetFile(id, "textures", ".png");
        if (file != null) {
            try (InputStream in = Files.newInputStream(file)) {
                BufferedImage image = argb(ImageIO.read(in));
                if (image != null) return image;
            }
        }
        return id.startsWith(NAMESPACE) ? image(id.substring(NAMESPACE.length()) + ".png") : null;
    }

    private @Nullable BufferedImage image(String path) throws IOException {
        try (InputStream in = loader.getResourceAsStream(IconAtlas.RESOURCE_ROOT + path)) {
            if (in == null) return null;
            return argb(ImageIO.read(in));
        }
    }

    private static @Nullable BufferedImage argb(@Nullable BufferedImage source) {
        if (source == null) return null;
        BufferedImage image = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        image.getGraphics().drawImage(source, 0, 0, null);
        return image;
    }

    /** Plik JSON {@code namespace:ścieżka} z folderu {@code folder}: najpierw z paczki, potem wbudowany. */
    private @Nullable JsonObject readJson(String id, String folder) throws IOException {
        Path file = assetFile(id, folder, ".json");
        if (file != null) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonElement json = JsonParser.parseReader(reader);
                return json.isJsonObject() ? json.getAsJsonObject() : null;
            }
        }
        if (!id.startsWith(NAMESPACE)) return null;
        String path = folder + "/" + id.substring(NAMESPACE.length()) + ".json";
        try (InputStream in = loader.getResourceAsStream(MODEL_ROOT + path)) {
            if (in == null) return null;
            JsonElement json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            return json.isJsonObject() ? json.getAsJsonObject() : null;
        }
    }

    /** Plik zasobu w paczce albo {@code null} (brak paczki, pliku lub ścieżka wychodząca poza paczkę). */
    private @Nullable Path assetFile(String id, String folder, String extension) {
        if (assets == null) return null;
        int colon = id.indexOf(':');
        Path file = assets.resolve(id.substring(0, colon)).resolve(folder)
                .resolve(id.substring(colon + 1) + extension).normalize();
        return file.startsWith(assets) && Files.isRegularFile(file) ? file : null;
    }

    /** {@code block/stone} -> {@code minecraft:block/stone}; małe litery, bez {@code .png}. */
    private static String resourceId(String raw) {
        String id = raw.trim().replace('\\', '/').toLowerCase(Locale.ROOT);
        if (id.endsWith(".png")) id = id.substring(0, id.length() - ".png".length());
        return id.contains(":") ? id : NAMESPACE + id;
    }

    private static @Nullable String string(@Nullable JsonObject json, String key) {
        return json != null && json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : null;
    }

    /** Tekstura w modelu: napis albo obiekt {@code {"sprite": ...}} (np. szkło z {@code force_translucent}). */
    private static @Nullable String sprite(JsonElement value) {
        if (value.isJsonPrimitive()) return value.getAsString();
        return value.isJsonObject() ? string(value.getAsJsonObject(), "sprite") : null;
    }

    private static float angle(JsonObject rotation) {
        return rotation.has("angle") ? rotation.get("angle").getAsFloat() : 0;
    }

    private static float[] vector(@Nullable JsonObject json, String key, float[] fallback) {
        if (json == null || !json.has(key) || !json.get(key).isJsonArray()) return fallback;
        JsonArray array = json.getAsJsonArray(key);
        float[] result = new float[array.size()];
        for (int i = 0; i < result.length; i++) result[i] = array.get(i).getAsFloat();
        return result;
    }
}
