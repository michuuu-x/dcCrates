package pl.dcplugins.crates.config;

import net.kyori.adventure.text.format.TextColor;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;

/**
 * menus/roll.yml: napisy, kolory i przyciski okna animacji ROLL.
 */
public class RollMenuConfig {

    private static final int CURRENT_VERSION = 5;
    private static final String RESOURCE = "menus/roll.yml";
    private static final int MIN_VISIBLE_SLOTS = 3;
    private static final int MAX_VISIBLE_SLOTS = 15;
    private static final int MIN_SCALE = 1;
    private static final int MAX_SCALE = 4;

    /** Napis i szerokość przycisku okna. */
    public record Button(String text, int width) {
    }

    private final JavaPlugin plugin;
    private final File file;
    private FileConfiguration config;

    public RollMenuConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), RESOURCE);
    }

    public void load() {
        if (!file.exists()) {
            plugin.saveResource(RESOURCE, false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        boolean changed = YamlUpdater.addMissing(plugin, RESOURCE, config);
        if (config.getInt("version", 0) < CURRENT_VERSION) {
            migrateDefaults();
            config.set("version", CURRENT_VERSION);
            changed = true;
        }
        if (changed) {
            try {
                config.save(file);
            } catch (IOException e) {
                plugin.getLogger().warning("Nie udało się zapisać " + RESOURCE + ": " + e.getMessage());
            }
        }
    }

    /** Stare wartości domyślne (niezmienione przez admina) zamienione na nowe. */
    private void migrateDefaults() {
        int version = config.getInt("version", 0);
        if (version < 3) {
            if (config.getInt("top-padding", -1) == 45) config.set("top-padding", 70);
            if ("#B6B6B6".equalsIgnoreCase(config.getString("colors.default-slot", ""))) {
                config.set("colors.default-slot", "#8B8B8B");
            }
        }
        if (version < 4) {
            // Wersja 4: pasek i końcówki to kolorowe tekstury Minecrafta (biel = bez zabarwienia),
            // jedno krycie rzadkości zastąpione gradientem
            replaceDefault("colors.strip", "#1B2236", "#FFFFFF");
            replaceDefault("colors.panel", "#E6E6E6", "#FFFFFF");
            config.set("rarity-opacity", null);
        }
    }

    private void replaceDefault(String path, String oldValue, String newValue) {
        if (oldValue.equalsIgnoreCase(config.getString(path, ""))) config.set(path, newValue);
    }

    public String title() {
        return config.getString("title", "<crate_name>");
    }

    public String massTitle() {
        return config.getString("mass-title", "<crate_name> x<amount>");
    }

    public String rewardName() {
        return config.getString("reward-name", "<name>");
    }

    public String amountSuffix() {
        return config.getString("amount-suffix", "");
    }

    /** Liczba widocznych slotów paska: nieparzysta, 3-15. */
    public int visibleSlots() {
        int value = Math.clamp(config.getInt("visible-slots", 9), MIN_VISIBLE_SLOTS, MAX_VISIBLE_SLOTS);
        return value % 2 == 0 ? value + 1 : value;
    }

    /** Powiększenie okna (tekstury i czcionki w paczce są budowane w tej skali): 1-4. */
    public int scale() {
        return Math.clamp(config.getInt("scale", 2), MIN_SCALE, MAX_SCALE);
    }

    /** Odstęp od góry okna kręcenia ({@code result = false}) albo wygranej w px GUI (0 = bez odstępu). */
    public int topPadding(boolean result) {
        return result
                ? Math.max(0, config.getInt("result-top-padding", 35))
                : Math.max(0, config.getInt("top-padding", 70));
    }

    /** Odstęp od góry okna kręcenia przy masowym otwieraniu (kilka rzędów paska). */
    public int massTopPadding() {
        return Math.max(0, config.getInt("mass-top-padding", 0));
    }

    /** Powiększenie nazwy nagrody nad paskiem (1-4; 1 = zwykły tekst). */
    public int rewardNameScale() {
        return Math.clamp(config.getInt("reward-name-scale", 2), MIN_SCALE, MAX_SCALE);
    }

    /** Powiększenie liczby sztuk w ramce wygranej względem zwykłego tekstu (1-2, np. 1.5). */
    public double frameCountScale() {
        return Math.clamp(config.getDouble("frame-count-scale", 1.5), 1.0, 2.0);
    }

    /** Wielkość liczby sztuk w slocie paska względem zwykłego tekstu (0.5-1, np. 0.75). */
    public double stripCountScale() {
        return Math.clamp(config.getDouble("strip-count-scale", 0.75), 0.5, 1.0);
    }

    /** Czy przy masowym otwieraniu nad każdym rzędem paska jest nazwa nagrody pod wskaźnikiem. */
    public boolean massRewardNames() {
        return config.getBoolean("mass-reward-names", true);
    }

    /** Czy nazwy nad rzędami przy masowym otwieraniu są powiększone jak nad paskiem ({@code reward-name-scale}). */
    public boolean massRewardNamesBig() {
        return config.getBoolean("mass-reward-names-big", true);
    }

    /** Najwięcej ramek w jednym rzędzie okna wygranej przy masowym otwieraniu (1-10). */
    public int framesPerRow() {
        return Math.clamp(config.getInt("frames-per-row", 5), 1, 10);
    }

    /** Krycie tła rzadkości u góry ({@code top = true}) albo u dołu wnętrza slotu: 0-100 %. */
    public int rarityOpacity(boolean top) {
        return top
                ? Math.clamp(config.getInt("rarity-opacity-top", 20), 0, 100)
                : Math.clamp(config.getInt("rarity-opacity-bottom", 70), 0, 100);
    }

    public TextColor color(String key, String fallback) {
        TextColor color = TextColor.fromHexString(config.getString("colors." + key, fallback));
        return color != null ? color : TextColor.fromHexString(fallback);
    }

    public Button skipButton() {
        return button("skip-button", "Pomiń", 200);
    }

    public Button claimButton() {
        return button("claim-button", "Odbierz", 150);
    }

    public Button openAgainButton() {
        return button("open-again-button", "Otwórz ponownie", 150);
    }

    /** Napis "ile kluczy zostało" w polskiej formie liczby mnogiej; 0 = brak kluczy. */
    public String keysLeft(int amount) {
        if (amount <= 0) {
            return config.getString("no-keys-left", "");
        }
        int lastTwo = amount % 100;
        int last = amount % 10;
        String key;
        if (amount == 1) {
            key = "keys-left-one";
        } else if (last >= 2 && last <= 4 && (lastTwo < 12 || lastTwo > 14)) {
            key = "keys-left-few";
        } else {
            key = "keys-left-many";
        }
        return config.getString(key, "");
    }

    private Button button(String path, String text, int width) {
        return new Button(config.getString(path + ".text", text), Math.max(1, config.getInt(path + ".width", width)));
    }
}
