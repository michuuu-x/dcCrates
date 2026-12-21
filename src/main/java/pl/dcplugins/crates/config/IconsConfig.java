package pl.dcplugins.crates.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.util.MaterialPattern;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * icons.yml: która tekstura Minecrafta jest ikoną przedmiotu w oknie animacji ROLL. Bloki, które w ekwipunku są
 * modelem 3D (schody, płyty...), dostają teksturę bloku bazowego. Plik nie jest uzupełniany o brakujące klucze,
 * więc usunięty wpis zostaje usunięty.
 */
public class IconsConfig {

    private static final String FILE = "icons.yml";
    private static final String BLOCK_PREFIX = "block/";
    private static final String ITEM_PREFIX = "item/";

    private final JavaPlugin plugin;
    private List<MaterialPattern> itemTexturedBlocks = List.of();
    private Map<String, String> suffixes = Map.of();
    private Map<String, String> shapeTextures = Map.of();
    private Map<String, String> textures = Map.of();
    private static final int DEFAULT_DETAIL = 3;
    private static final int MIN_DETAIL = 1;
    private static final int MAX_DETAIL = 4;

    private boolean blockModels = true;
    private boolean nexoItems = true;
    private boolean playerHeads = true;
    private int blockModelDetail = DEFAULT_DETAIL;

    public IconsConfig(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File file = new File(plugin.getDataFolder(), FILE);
        if (!file.exists()) {
            plugin.saveResource(FILE, false);
        }
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

        List<MaterialPattern> patterns = new ArrayList<>();
        for (String raw : config.getStringList("item-textured-blocks")) patterns.add(MaterialPattern.of(raw));
        itemTexturedBlocks = List.copyOf(patterns);

        Map<String, String> suffixMap = new LinkedHashMap<>();
        ConfigurationSection suffixSection = config.getConfigurationSection("shape-suffixes");
        if (suffixSection != null) {
            for (String key : suffixSection.getKeys(false)) {
                suffixMap.put(MaterialPattern.normalize(key), MaterialPattern.normalize(suffixSection.getString(key, "")));
            }
        }
        suffixes = suffixMap;
        shapeTextures = textureMap(config.getConfigurationSection("shape-textures"));
        textures = textureMap(config.getConfigurationSection("textures"));
        blockModels = config.getBoolean("block-models", true);
        nexoItems = config.getBoolean("nexo-items", true);
        playerHeads = config.getBoolean("player-heads", true);
        blockModelDetail = Math.clamp(config.getInt("block-model-detail", DEFAULT_DETAIL), MIN_DETAIL, MAX_DETAIL);
    }

    /**
     * Szczegółowość ikon 3D bloków: pikseli obrazu na piksel GUI ({@code block-model-detail}, 1-4);
     * 0 = bloki jako płaskie tekstury ({@code block-models: false}).
     */
    public int blockModelDetail() {
        return blockModels ? blockModelDetail : 0;
    }

    /** Czy przedmioty Nexo dostają w oknie ROLL własne tekstury z plików Nexo ({@code nexo-items}). */
    public boolean nexoItems() {
        return nexoItems;
    }

    /** Głowy graczy ze skinem jako ikony 3D (skin pobierany przy budowaniu paczki). */
    public boolean playerHeads() {
        return playerHeads;
    }

    /** Ścieżka tekstury przedmiotu, np. {@code item/diamond} albo {@code block/oak_planks}. */
    public String texture(Material material) {
        String name = material.name();
        if (itemTextured(material)) return ITEM_PREFIX + lower(name);
        String manual = textures.get(name);
        if (manual != null) return manual;
        if (!material.isBlock()) return ITEM_PREFIX + lower(name);

        for (Map.Entry<String, String> suffix : suffixes.entrySet()) {
            if (!name.endsWith(suffix.getKey()) || name.length() == suffix.getKey().length()) continue;
            String base = name.substring(0, name.length() - suffix.getKey().length()) + suffix.getValue();
            return shapeTextures.getOrDefault(base, BLOCK_PREFIX + lower(base));
        }
        return BLOCK_PREFIX + lower(name);
    }

    private boolean itemTextured(Material material) {
        for (MaterialPattern pattern : itemTexturedBlocks) {
            if (pattern.matches(material)) return true;
        }
        return false;
    }

    private static Map<String, String> textureMap(ConfigurationSection section) {
        Map<String, String> map = new HashMap<>();
        if (section == null) return map;
        for (String key : section.getKeys(false)) {
            String value = section.getString(key, "");
            if (!value.isBlank()) map.put(MaterialPattern.normalize(key), value.trim());
        }
        return map;
    }

    private static String lower(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
