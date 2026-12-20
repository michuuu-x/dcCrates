package pl.dcplugins.crates.integration;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Tekstury przedmiotów Nexo do ikon okna ROLL, czytane wprost z plików Nexo ({@code plugins/Nexo/items/**.yml}
 * i {@code plugins/Nexo/pack/assets}). Nie używa API Nexo, więc działa też przy starcie serwera, zanim Nexo
 * się włączy i wczyta przedmioty.
 * <p>
 * Tekstura przedmiotu to {@code Pack.texture}, pierwsza z {@code Pack.textures} (lista albo {@code layer0})
 * albo {@code layer0} modelu z {@code Pack.model}. Przedmiot z modelem 3D (bez {@code layer0}, np. z Blockbench)
 * dostaje sam klucz modelu - ikonę rysuje się z modelu ({@link #assetsFolder()}).
 */
public class NexoTextureReader {

    /**
     * Ikona przedmiotu: klucz {@code namespace:ścieżka} (wspólny dla przedmiotów z tą samą teksturą / modelem)
     * i obraz tekstury; {@code image == null} - {@code key} to model 3D do narysowania.
     */
    public record Texture(String key, @Nullable BufferedImage image) {

        public boolean model() {
            return image == null;
        }
    }

    private static final String ITEMS_FOLDER = "items";
    private static final String ASSETS_FOLDER = "pack/assets";
    private static final String PNG = ".png";
    private static final String LAYER0 = "layer0";
    private static final String DEFAULT_NAMESPACE = "minecraft";

    private final Path nexoFolder;

    /** @param pluginsFolder folder {@code plugins} serwera */
    public NexoTextureReader(File pluginsFolder) {
        this.nexoFolder = pluginsFolder.toPath().resolve(NexoHook.PLUGIN_NAME);
    }

    /** Folder {@code assets} paczki Nexo (modele i tekstury). */
    public Path assetsFolder() {
        return nexoFolder.resolve(ASSETS_FOLDER);
    }

    /** ID przedmiotu Nexo (małymi literami) → ikona; pusta mapa bez folderu Nexo. */
    public Map<String, Texture> read() throws IOException {
        Path items = nexoFolder.resolve(ITEMS_FOLDER);
        if (!Files.isDirectory(items)) return Map.of();
        Map<String, Texture> result = new LinkedHashMap<>();
        Map<String, BufferedImage> loaded = new HashMap<>();
        List<Path> files;
        try (Stream<Path> stream = Files.walk(items)) {
            files = stream.filter(path -> path.toString().toLowerCase(Locale.ROOT).endsWith(".yml")).sorted().toList();
        }
        for (Path file : files) {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file.toFile());
            for (String id : config.getKeys(false)) {
                ConfigurationSection pack = config.getConfigurationSection(id + ".Pack");
                if (pack == null) continue;
                String key = textureKey(pack);
                if (key != null) {
                    BufferedImage image = loaded.computeIfAbsent(key, this::loadTexture);
                    if (image != null) result.put(id.toLowerCase(Locale.ROOT), new Texture(key, image));
                    continue;
                }
                // Model 3D bez layer0 - ikona rysowana z modelu
                String model = pack.getString("model");
                if (model != null && !model.isBlank() && Files.isRegularFile(assetFile(normalize(model), "models", ".json"))) {
                    result.put(id.toLowerCase(Locale.ROOT), new Texture(normalize(model), null));
                }
            }
        }
        return result;
    }

    private @Nullable String textureKey(ConfigurationSection pack) {
        String texture = pack.getString("texture");
        if (texture != null && !texture.isBlank()) return normalize(texture);
        if (pack.isList("textures")) {
            List<String> list = pack.getStringList("textures");
            if (!list.isEmpty()) return normalize(list.getFirst());
        }
        ConfigurationSection textures = pack.getConfigurationSection("textures");
        if (textures != null) {
            String layer = textures.getString(LAYER0);
            if (layer == null) {
                for (String name : textures.getKeys(false)) {
                    layer = textures.getString(name);
                    if (layer != null) break;
                }
            }
            if (layer != null && !layer.isBlank()) return normalize(layer);
        }
        String model = pack.getString("model");
        return model != null && !model.isBlank() ? modelLayer0(normalize(model)) : null;
    }

    /** {@code layer0} z pliku modelu w paczce Nexo. */
    private @Nullable String modelLayer0(String model) {
        Path file = assetFile(model, "models", ".json");
        if (!Files.isRegularFile(file)) return null;
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonElement root = JsonParser.parseReader(reader);
            if (!root.isJsonObject()) return null;
            JsonObject textures = root.getAsJsonObject().getAsJsonObject("textures");
            if (textures == null || !textures.has(LAYER0)) return null;
            return normalize(textures.get(LAYER0).getAsString());
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Pierwsza klatka tekstury jako kwadrat (tekstury animowane są wyższe niż szerokie). */
    private @Nullable BufferedImage loadTexture(String key) {
        Path file = assetFile(key, "textures", PNG);
        if (!Files.isRegularFile(file)) return null;
        try {
            BufferedImage source = ImageIO.read(file.toFile());
            if (source == null || source.getWidth() == 0) return null;
            int size = Math.min(source.getWidth(), source.getHeight());
            BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
            image.getGraphics().drawImage(source, 0, 0, null);
            return image;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private Path assetFile(String key, String folder, String extension) {
        int colon = key.indexOf(':');
        return nexoFolder.resolve(ASSETS_FOLDER).resolve(key.substring(0, colon)).resolve(folder)
                .resolve(key.substring(colon + 1) + extension);
    }

    /** {@code namespace:ścieżka} bez {@code .png}; bez przestrzeni nazw - {@code minecraft}. */
    private static String normalize(String raw) {
        String value = raw.trim().replace('\\', '/').toLowerCase(Locale.ROOT);
        if (value.endsWith(PNG)) value = value.substring(0, value.length() - PNG.length());
        return value.indexOf(':') >= 0 ? value : DEFAULT_NAMESPACE + ":" + value;
    }
}
