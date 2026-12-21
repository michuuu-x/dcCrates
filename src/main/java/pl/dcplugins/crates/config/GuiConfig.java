package pl.dcplugins.crates.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Menu GUI: każde menu ma własny plik {@code menus/<menu>.yml}. Wszystkie są składane w pamięci w jedną
 * konfigurację z sekcją na menu ({@code preview.title}, {@code crate-editor.slot-name}...), więc menu czytają
 * swoje klucze tak samo jak wcześniej ze wspólnego {@code gui.yml}.
 * <p>
 * Stary {@code gui.yml} jest przy pierwszym starcie rozdzielany na pliki menu (z zachowaniem zmian admina)
 * i zmieniany na {@code gui.yml.old}.
 */
public class GuiConfig {

    private static final int CURRENT_VERSION = 15;
    /** Wersja 13: menu flag o rząd wyższe - ostatnia flaga zeszła z ramki pod pierwszą flagę. */
    private static final Map<String, Integer> OLD_ITEM_FLAGS_LAYOUT = Map.of(
            "size", 27, "flag-slots.HIDE_ARMOR_TRIM", 17, "back-slot", 22, "main-menu-slot", 18);
    private static final Map<String, Integer> NEW_ITEM_FLAGS_LAYOUT = Map.of(
            "size", 36, "flag-slots.HIDE_ARMOR_TRIM", 19, "back-slot", 31, "main-menu-slot", 27);
    /** Wersja 11: opis usuwania ostatniej linii lore klucza, pod linią o szablonie. */
    private static final String KEY_LORE_TEMPLATE_LINE =
            "<gradient:#FF6E1B:#FFAC27>Kliknij prawym</gradient> <dark_gray>|</dark_gray> <white>żeby użyć szablonu";
    private static final String KEY_LORE_REMOVE_LINE =
            "<gradient:#FF6E1B:#FFAC27>SHIFT + Kliknij prawym</gradient> <dark_gray>|</dark_gray> <white>żeby usunąć ostatnią linię";
    /** Wersja 12: przełączanie wartości zastąpione wyborem w oknie dialogowym, flagi z opisem. */
    private static final String TOGGLE_LINE =
            "<gradient:#FF6E1B:#FFAC27>Kliknij</gradient> <dark_gray>|</dark_gray> <white>żeby przełączyć";
    private static final String CHOOSE_LINE =
            "<gradient:#FF6E1B:#FFAC27>Kliknij</gradient> <dark_gray>|</dark_gray> <white>żeby wybrać";
    private static final List<String> OLD_FLAG_LORE = List.of(
            "<dark_gray>•</dark_gray> <white>Status<dark_gray>:</dark_gray> <status>",
            "",
            TOGGLE_LINE);
    /** Wersja 10: opisy nazwy i lore klucza sprzed szablonu key-template. */
    private static final List<String> OLD_KEY_NAME_LORE = List.of(
            "<dark_gray>•</dark_gray> <white>Aktualna<dark_gray>:</dark_gray> <value>",
            "",
            "<gradient:#FF6E1B:#FFAC27>Kliknij</gradient> <dark_gray>|</dark_gray> <white>żeby zmienić");
    private static final List<String> OLD_KEY_LORE_LORE = List.of(
            "<dark_gray>•</dark_gray> <white>Linii<dark_gray>:</dark_gray> <#fcb138><amount>",
            "",
            "<gradient:#FF6E1B:#FFAC27>Kliknij</gradient> <dark_gray>|</dark_gray> <white>żeby dodać");
    /** Wersja 8: klucz skrzynki i powiązaną skrzynię wybiera się z listy, nie przez ID na czacie. */
    private static final String OLD_CRATE_KEY_LINE =
            "<gradient:#FF6E1B:#FFAC27>Kliknij</gradient> <dark_gray>|</dark_gray> <white>żeby zmienić <dark_gray>(</dark_gray>ID klucza<dark_gray>)</dark_gray>";
    private static final String NEW_CRATE_KEY_LINE =
            "<gradient:#FF6E1B:#FFAC27>Kliknij</gradient> <dark_gray>|</dark_gray> <white>żeby wybrać klucz z listy";
    private static final String OLD_LINKED_CRATE_LINE =
            "<gradient:#FF6E1B:#FFAC27>Kliknij</gradient> <dark_gray>|</dark_gray> <white>żeby zmienić";
    private static final List<String> NEW_LINKED_CRATE_LINES = List.of(
            "<gradient:#FF6E1B:#FFAC27>Kliknij</gradient> <dark_gray>|</dark_gray> <white>żeby wybrać skrzynię z listy",
            "<gradient:#FF6E1B:#FFAC27>Kliknij prawym</gradient> <dark_gray>|</dark_gray> <white>żeby wyczyścić");
    /** Wersja 7: nowy układ edytora skrzynki - stare i nowe domyślne sloty (oraz rozmiar). */
    private static final Map<String, Integer> OLD_CRATE_EDITOR_LAYOUT = Map.ofEntries(
            Map.entry("size", 45), Map.entry("slot-name", 10), Map.entry("slot-key", 12), Map.entry("slot-model", 13),
            Map.entry("slot-hologram", 14), Map.entry("slot-rewards", 16), Map.entry("slot-description", 17),
            Map.entry("slot-crate-item", 27), Map.entry("slot-animation", 28), Map.entry("slot-animation-type", 29),
            Map.entry("slot-block-bind", 30), Map.entry("slot-block-unbind", 31), Map.entry("slot-block-material", 32),
            Map.entry("slot-rarity-weights", 33), Map.entry("slot-preview", 34), Map.entry("slot-knockback", 35),
            Map.entry("slot-permission-required", 36), Map.entry("slot-open-commands", 37),
            Map.entry("slot-open-limit", 38), Map.entry("slot-back", 41), Map.entry("main-menu-slot", 39),
            Map.entry("slot-delete", 44));
    private static final Map<String, Integer> NEW_CRATE_EDITOR_LAYOUT = Map.ofEntries(
            Map.entry("size", 54), Map.entry("slot-name", 10), Map.entry("slot-key", 11), Map.entry("slot-model", 12),
            Map.entry("slot-hologram", 13), Map.entry("slot-rewards", 14), Map.entry("slot-description", 15),
            Map.entry("slot-crate-item", 16), Map.entry("slot-animation", 19), Map.entry("slot-animation-type", 20),
            Map.entry("slot-block-bind", 21), Map.entry("slot-block-unbind", 22), Map.entry("slot-block-material", 23),
            Map.entry("slot-rarity-weights", 24), Map.entry("slot-preview", 25), Map.entry("slot-knockback", 28),
            Map.entry("slot-permission-required", 29), Map.entry("slot-open-commands", 30),
            Map.entry("slot-open-limit", 31), Map.entry("slot-back", 45), Map.entry("main-menu-slot", 49),
            Map.entry("slot-delete", 53));
    /** Wersja 7: nowy układ edytora klucza - stare i nowe domyślne sloty. */
    private static final Map<String, Integer> OLD_KEY_EDITOR_LAYOUT = Map.of(
            "slot-material", 10, "slot-model", 11, "slot-name", 12, "slot-lore", 14, "slot-glow", 16,
            "slot-virtual", 9, "slot-linked-crate", 17, "slot-back", 26, "main-menu-slot", 18, "slot-delete", 24);
    private static final Map<String, Integer> NEW_KEY_EDITOR_LAYOUT = Map.of(
            "slot-material", 10, "slot-model", 11, "slot-name", 12, "slot-lore", 13, "slot-glow", 14,
            "slot-virtual", 15, "slot-linked-crate", 16, "slot-back", 18, "main-menu-slot", 22, "slot-delete", 26);
    private static final List<String> OLD_BLOCK_MATERIAL_LORE = List.of(
            "<gray>Aktualny<dark_gray>:</dark_gray> <white><value>", "", "<gray>Trzymaj przedmiot i kliknij, aby zmienić");
    private static final List<String> NEW_BLOCK_MATERIAL_LORE = List.of(
            "<gray>Aktualny<dark_gray>:</dark_gray> <white><value>", "", "<gray>Kliknij, a potem kliknij blok",
            "<gray>w swoim ekwipunku, aby zmienić");
    private static final List<String> OLD_ADD_REWARD_LORE = List.of(
            "<gray>Trzymaj przedmiot w ręce i kliknij,", "<gray>aby dodać go jako nagrodę");
    private static final List<String> NEW_ADD_REWARD_LORE = List.of(
            "<gray>Kliknij przedmiot w swoim ekwipunku,", "<gray>aby dodać go jako nagrodę");
    private static final String OLD_ANIMATION_RESET_LINE =
            "<dark_gray>•</dark_gray> <white>Kliknij ustawioną, żeby wrócić do config.yml";
    private static final String NEW_ANIMATION_CLEAR_LINE =
            "<gradient:#FF6E1B:#FFAC27>SHIFT + LPM</gradient> <dark_gray>|</dark_gray> <white>wyczyść wybraną animację";
    private static final String NEW_ANIMATION_DISABLE_LINE =
            "<gradient:#FF6E1B:#FFAC27>SHIFT + LPM</gradient> <dark_gray>|</dark_gray> <white>wyłącz tę animację dla skrzynki";
    private static final String FOLDER = "menus/";
    private static final String LEGACY_FILE = "gui.yml";
    private static final String LEGACY_SUFFIX = ".old";
    private static final String VERSION_KEY = "version";
    /** Menu w plikach menus/<nazwa>.yml (menus/roll.yml ma własną klasę: RollMenuConfig); global = wspólne ustawienia. */
    private static final List<String> MENUS = List.of(
            "preview", "opening", "mass-open-select", "mass-open-confirm", "mass-open-animation", "main-menu",
            "key-list", "crate-list", "crate-description", "hologram-lines", "rarity-select", "reward-edit", "item-flags",
            "crate-open-commands", "command-list", "reward-list", "crate-editor", "crate-effects", "key-editor", "model-select", "animation-select", "key-select", "crate-select", "rarity-list", "rarity-edit", "global");

    private final JavaPlugin plugin;
    private FileConfiguration config = new YamlConfiguration();

    public GuiConfig(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        File legacyFile = new File(plugin.getDataFolder(), LEGACY_FILE);
        YamlConfiguration legacy = legacyFile.exists() ? YamlConfiguration.loadConfiguration(legacyFile) : null;

        YamlConfiguration combined = new YamlConfiguration();
        for (String menu : MENUS) {
            YamlConfiguration menuConfig = loadMenu(menu, legacy);
            for (String key : menuConfig.getKeys(true)) {
                if (key.equals(VERSION_KEY) || menuConfig.isConfigurationSection(key)) continue;
                combined.set(menu + "." + key, menuConfig.get(key));
            }
        }
        this.config = combined;

        if (legacy != null) {
            File backup = new File(plugin.getDataFolder(), LEGACY_FILE + LEGACY_SUFFIX);
            if (!legacyFile.renameTo(backup)) {
                plugin.getLogger().warning("Nie udało się zmienić nazwy " + LEGACY_FILE + " na " + backup.getName());
            }
        }
    }

    public void reload() {
        load();
    }

    public FileConfiguration raw() {
        return config;
    }

    /** Stare wartości domyślne (niezmienione przez admina) zamienione na nowe. */
    private void migrate(String menu, YamlConfiguration menuConfig) {
        int version = menuConfig.getInt(VERSION_KEY, 0);
        // Wersja 2: nagrodę dodaje się kliknięciem przedmiotu w ekwipunku, nie trzymaniem go w ręce
        if (version < 2 && menu.equals("reward-list")
                && menuConfig.getStringList("add-item-lore").equals(OLD_ADD_REWARD_LORE)) {
            menuConfig.set("add-item-lore", NEW_ADD_REWARD_LORE);
        }
        // Wersja 3: materiał bloku skrzynki też wybiera się kliknięciem bloku w ekwipunku
        if (version < 3 && menu.equals("crate-editor")
                && menuConfig.getStringList("slot-block-material-lore").equals(OLD_BLOCK_MATERIAL_LORE)) {
            menuConfig.set("slot-block-material-lore", NEW_BLOCK_MATERIAL_LORE);
        }
        // Wersja 4: jeden przycisk otwierania (LPM/SHIFT/PPM) zastąpiony trzema osobnymi (open-animation/
        // -instant/-mass, dopisywane z pliku w jarze) - stare klucze usunięte
        if (version < 4 && menu.equals("preview")) {
            for (String key : List.of("open-slot", "open-item-material", "open-item-name", "open-item-lore")) {
                menuConfig.set(key, null);
            }
        }
        // Wersja 5: edytory skrzynki i klucza zapisują zmiany od razu i przy zamknięciu - przycisk zapisu usunięty
        if (version < 5 && (menu.equals("crate-editor") || menu.equals("key-editor"))) {
            for (String key : List.of("slot-save", "slot-save-material", "slot-save-name", "slot-save-lore")) {
                menuConfig.set(key, null);
            }
        }
        // Wersja 6: wybór animacji czyści SHIFT + LPM (zamiast ponownego kliknięcia ustawionej animacji)
        if (version < 6 && menu.equals("animation-select")) {
            List<String> lore = new ArrayList<>(menuConfig.getStringList("entry-lore"));
            int index = lore.indexOf(OLD_ANIMATION_RESET_LINE);
            if (index >= 0) {
                lore.set(index, NEW_ANIMATION_CLEAR_LINE);
                menuConfig.set("entry-lore", lore);
            }
        }
        // Wersja 7: przyciski edytorów rzędami od slotu 10, powrót w lewym dolnym rogu, usuwanie w prawym
        if (version < 7 && menu.equals("crate-editor")) {
            replaceLayout(menuConfig, OLD_CRATE_EDITOR_LAYOUT, NEW_CRATE_EDITOR_LAYOUT);
        }
        if (version < 7 && menu.equals("key-editor")) {
            replaceLayout(menuConfig, OLD_KEY_EDITOR_LAYOUT, NEW_KEY_EDITOR_LAYOUT);
        }
        // Wersja 8: klucz skrzynki i powiązana skrzynia wybierane z listy (PPM czyści powiązaną skrzynię)
        if (version < 8 && menu.equals("crate-editor")) {
            replaceLoreLine(menuConfig, "slot-key-lore", OLD_CRATE_KEY_LINE, List.of(NEW_CRATE_KEY_LINE));
        }
        if (version < 8 && menu.equals("key-editor")) {
            replaceLoreLine(menuConfig, "slot-linked-crate-lore", OLD_LINKED_CRATE_LINE, NEW_LINKED_CRATE_LINES);
        }
        // Wersja 9: SHIFT + LPM wyłącza animację dla skrzynki (także tę z config.yml)
        if (version < 9 && menu.equals("animation-select")) {
            replaceLoreLine(menuConfig, "entry-lore", NEW_ANIMATION_CLEAR_LINE, List.of(NEW_ANIMATION_DISABLE_LINE));
        }
        // Wersja 10: nazwa i lore klucza pokazują źródło (szablon / własne), prawy klik wraca do szablonu
        if (version < 10 && menu.equals("key-editor")) {
            replaceWithDefault(menu, menuConfig, "slot-name-lore", OLD_KEY_NAME_LORE);
            replaceWithDefault(menu, menuConfig, "slot-lore-lore", OLD_KEY_LORE_LORE);
        }
        // Wersja 12: wartości wybiera się w oknie dialogowym zamiast przeklikiwania; flagi mają opis
        if (version < 12 && menu.equals("crate-effects")) {
            replaceLoreLines(menuConfig, "slot-shape-lore", List.of(
                    line("Kliknij", "następny kształt"), line("Kliknij prawym", "poprzedni kształt"),
                    line("SHIFT + Kliknij prawym", "z config.yml")), List.of(line("Kliknij", "żeby wybrać kształt")));
            replaceLoreLines(menuConfig, "slot-particle-lore", List.of(
                    line("Kliknij", "następna cząsteczka"), line("Kliknij prawym", "poprzednia cząsteczka"),
                    line("SHIFT + Kliknij prawym", "z config.yml")), List.of(line("Kliknij", "żeby wybrać cząsteczkę")));
            replaceLoreLines(menuConfig, "slot-rewards-count-lore", List.of(
                    line("Kliknij", "żeby dodać"), line("Kliknij prawym", "żeby odjąć")),
                    List.of(line("Kliknij", "żeby ustawić liczbę")));
        }
        if (version < 12 && menu.equals("crate-editor")) {
            replaceLoreLine(menuConfig, "slot-animation-type-lore", TOGGLE_LINE, List.of(CHOOSE_LINE));
            replaceLoreLine(menuConfig, "slot-rarity-weights-lore", TOGGLE_LINE, List.of(CHOOSE_LINE));
        }
        if (version < 12 && menu.equals("reward-edit")) {
            replaceLoreLine(menuConfig, "slot-type-lore", TOGGLE_LINE, List.of(CHOOSE_LINE));
        }
        if (version < 12 && menu.equals("item-flags")) {
            replaceWithDefault(menu, menuConfig, "flag-lore", OLD_FLAG_LORE);
        }
        // Wersja 13: menu flag ma 4 rzędy, HIDE_ARMOR_TRIM nie stoi już na prawej ramce
        if (version < 13 && menu.equals("item-flags")) {
            replaceLayout(menuConfig, OLD_ITEM_FLAGS_LAYOUT, NEW_ITEM_FLAGS_LAYOUT);
        }
        // Wersja 14: przycisk "Szansa" zastąpiony przyciskiem "Waga" (system wag) - slot i materiał zostają,
        // nazwa i opis z pliku w jarze (dopisane wcześniej), stare klucze usunięte
        if (version < 14 && menu.equals("reward-edit")) {
            for (String suffix : List.of("", "-material")) {
                if (menuConfig.isSet("slot-chance" + suffix)) {
                    menuConfig.set("slot-weight" + suffix, menuConfig.get("slot-chance" + suffix));
                }
            }
            for (String suffix : List.of("", "-material", "-name", "-lore")) {
                menuConfig.set("slot-chance" + suffix, null);
            }
        }
        // Wersja 15: edycja nagrody ma 4 rzędy (limity, cooldowny, zastępcza, ogłoszenie, opis w rzędzie 3)
        if (version < 15 && menu.equals("reward-edit")) {
            replaceLayout(menuConfig, Map.of("size", 27, "slot-back", 22, "main-menu-slot", 18),
                    Map.of("size", 36, "slot-back", 31, "main-menu-slot", 27));
        }
        // Wersja 11: SHIFT + PPM usuwa ostatnią linię lore klucza (dopisane pod linią o szablonie)
        if (version < 11 && menu.equals("key-editor")) {
            List<String> lore = menuConfig.getStringList("slot-lore-lore");
            if (!lore.contains(KEY_LORE_REMOVE_LINE)) {
                replaceLoreLine(menuConfig, "slot-lore-lore", KEY_LORE_TEMPLATE_LINE,
                        List.of(KEY_LORE_TEMPLATE_LINE, KEY_LORE_REMOVE_LINE));
            }
        }
    }

    /** Podmienia listę na tę z pliku w jarze, jeśli admin jej nie zmienił. */
    private void replaceWithDefault(String menu, YamlConfiguration menuConfig, String path, List<String> oldValue) {
        if (!menuConfig.getStringList(path).equals(oldValue)) return;
        YamlConfiguration defaults = YamlUpdater.loadResource(plugin, FOLDER + menu + ".yml");
        if (defaults != null) menuConfig.set(path, defaults.getStringList(path));
    }

    /** Domyślna linia akcji w opisie przycisku: "<akcja> | <opis>". */
    private static String line(String action, String text) {
        return "<gradient:#FF6E1B:#FFAC27>" + action + "</gradient> <dark_gray>|</dark_gray> <white>" + text;
    }

    /** Zamienia kilka kolejnych, niezmienionych przez admina linii opisu na nowe linie. */
    private void replaceLoreLines(YamlConfiguration menuConfig, String path, List<String> oldLines, List<String> newLines) {
        List<String> lore = new ArrayList<>(menuConfig.getStringList(path));
        int index = java.util.Collections.indexOfSubList(lore, oldLines);
        if (index < 0) return;
        lore.subList(index, index + oldLines.size()).clear();
        lore.addAll(index, newLines);
        menuConfig.set(path, lore);
    }

    /** Zamienia jedną niezmienioną przez admina linię opisu na nowe linie. */
    private void replaceLoreLine(YamlConfiguration menuConfig, String path, String oldLine, List<String> newLines) {
        List<String> lore = new ArrayList<>(menuConfig.getStringList(path));
        int index = lore.indexOf(oldLine);
        if (index < 0) return;
        lore.remove(index);
        lore.addAll(index, newLines);
        menuConfig.set(path, lore);
    }

    /** Podmienia układ slotów tylko, gdy admin nie zmienił żadnego z nich (inaczej przyciski mogłyby na siebie nachodzić). */
    private void replaceLayout(YamlConfiguration menuConfig, Map<String, Integer> oldLayout, Map<String, Integer> newLayout) {
        for (Map.Entry<String, Integer> entry : oldLayout.entrySet()) {
            if (menuConfig.getInt(entry.getKey(), Integer.MIN_VALUE) != entry.getValue()) return;
        }
        newLayout.forEach(menuConfig::set);
    }

    /** Plik menu z dopisanymi brakującymi kluczami; przy przenosinach z gui.yml - z wartościami admina. */
    private YamlConfiguration loadMenu(String menu, YamlConfiguration legacy) {
        String resource = FOLDER + menu + ".yml";
        File file = new File(plugin.getDataFolder(), resource);
        boolean created = !file.exists();
        if (created) {
            plugin.saveResource(resource, false);
        }
        YamlConfiguration menuConfig = YamlConfiguration.loadConfiguration(file);
        boolean changed = YamlUpdater.addMissing(plugin, resource, menuConfig);

        ConfigurationSection old = legacy != null ? legacy.getConfigurationSection(menu) : null;
        if (created && old != null) {
            for (String key : old.getKeys(true)) {
                if (!old.isConfigurationSection(key)) menuConfig.set(key, old.get(key));
            }
            changed = true;
        }
        if (menuConfig.getInt(VERSION_KEY, 0) < CURRENT_VERSION) {
            migrate(menu, menuConfig);
            menuConfig.set(VERSION_KEY, CURRENT_VERSION);
            changed = true;
        }
        if (changed) {
            try {
                menuConfig.save(file);
            } catch (IOException e) {
                plugin.getLogger().warning("Nie udało się zapisać " + resource + ": " + e.getMessage());
            }
        }
        return menuConfig;
    }
}
