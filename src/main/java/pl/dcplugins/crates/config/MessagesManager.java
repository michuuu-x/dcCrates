package pl.dcplugins.crates.config;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.integration.PlaceholderApiHook;
import pl.dcplugins.crates.util.TextUtil;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Wiadomości z messages.yml. Każda wysyłana wiadomość to sekcja z kanałami:
 * {@code message}, {@code message-list}, {@code actionbar}, {@code title}, {@code subtitle}
 * oraz czasy {@code time-title} / {@code time-subtitle} ("fade-in;stay;fade-out" w sekundach).
 * Zwykły string zamiast sekcji jest traktowany jak {@code message}.
 * <p>
 * {@code message} automatycznie dostaje prefix (chyba że sam zawiera {@code <prefix>} albo {@code <error-prefix>}),
 * {@code message-list} nie - prefixy są tam dostępne jako placeholdery {@code <prefix>} i {@code <error-prefix>}.
 * {@code <error-prefix>} to czerwony prefix błędów ({@code error-prefix} w messages.yml).
 */
public class MessagesManager {

    private static final int CURRENT_VERSION = 6;
    /** Domyślny tekst limitu otwarć sprzed v6 (sekundy zamiast sformatowanego czasu). */
    private static final String V5_OPEN_LIMIT =
            "<error-prefix><yellow>Osiągnięto limit otwarć tej skrzyni. Spróbuj ponownie za <white><seconds>s</white>.";
    /** Klucze sprzed systemu wag (v4), usuwane w v5. */
    private static final List<String> OLD_CHANCE_KEYS = List.of("editor.set-chance-title",
            "editor.reward-chance-updated", "editor.prompt-reward-chance", "editor.prompt-reward-chance-edit");
    /** Domyślny prefix do wersji 3 - w v4 zamieniany na "SKRZYNKI |" (prefix zmieniony przez admina zostaje). */
    private static final String V3_DEFAULT_PREFIX = "<gradient:#FF6E1B:#FFAC27><bold>DCCRATES |</bold></gradient> <reset>";
    private static final String OLD_CANCEL_BUTTON =
            "<dark_gray>[</dark_gray><color:#f01f1f><bold>ANULUJ</bold></color><dark_gray>]</dark_gray>";
    private static final String PREFIX_TAG = "<prefix>";
    private static final String ERROR_PREFIX_TAG = "<error-prefix>";
    private static final String OLD_DEFAULT_PREFIX = "<color:#05fa11>[dcCrates]</color> <gray>";
    private static final Title.Times DEFAULT_TIMES =
            Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(2), Duration.ofMillis(500));

    private final JavaPlugin plugin;
    private final PlaceholderApiHook placeholderApi;
    private final File file;
    private FileConfiguration config;

    public MessagesManager(JavaPlugin plugin, PlaceholderApiHook placeholderApi) {
        this.plugin = plugin;
        this.placeholderApi = placeholderApi;
        this.file = new File(plugin.getDataFolder(), "messages.yml");
    }

    public void load() {
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        migrate();
    }

    public void reload() {
        load();
    }

    private void migrate() {
        boolean changed = false;
        String currentPrefix = config.getString("prefix");
        boolean oldDefaultPrefix = (config.getInt("version", 0) < 2 && OLD_DEFAULT_PREFIX.equals(currentPrefix))
                || (config.getInt("version", 0) < 4 && V3_DEFAULT_PREFIX.equals(currentPrefix));
        if (oldDefaultPrefix) {
            // stary domyślny prefix -> aktualny domyślny z messages.yml w jarze
            YamlConfiguration defaults = YamlUpdater.loadResource(plugin, "messages.yml");
            if (defaults != null) {
                config.set("prefix", defaults.getString("prefix"));
                changed = true;
            }
        }
        if (config.getInt("version", 0) < 3) {
            migrateToV3();
            changed = true;
        }
        if (config.getInt("version", 0) < 5) {
            // v5: system wag - "szansa" nagrody to teraz "waga"; nowe klucze dopisze addMissing
            for (String key : OLD_CHANCE_KEYS) {
                config.set(key, null);
            }
            changed = true;
        }
        if (config.getInt("version", 0) < 6 && V5_OPEN_LIMIT.equals(config.getString("crate.open-limit-reached.message"))) {
            // v6: cooldowny jako czas "1h 5m" (<time>) - niezmieniony domyślny tekst dostaje nową wersję
            config.set("crate.open-limit-reached", null);
            changed = true;
        }
        changed |= YamlUpdater.addMissing(plugin, "messages.yml", config);
        if (config.getInt("version", 0) < CURRENT_VERSION) {
            config.set("version", CURRENT_VERSION);
            changed = true;
        }
        if (changed) {
            save();
        }
    }

    /**
     * v2 -> v3: wartości wpisuje się w oknie dialogowym zamiast na czacie. Pytania edytora tracą
     * {@code <prefix>} (to opis w oknie), znika podpowiedź czatu, a stary przycisk "[ANULUJ]" dostaje
     * wygląd przycisku okna.
     */
    private void migrateToV3() {
        ConfigurationSection editor = config.getConfigurationSection("editor");
        if (editor != null) {
            for (String key : editor.getKeys(false)) {
                String text = editor.getString(key);
                if (!editor.isString(key) || text == null || !text.startsWith(PREFIX_TAG)) continue;
                if (key.startsWith("prompt-") || (key.startsWith("set-") && key.endsWith("-title"))) {
                    editor.set(key, text.substring(PREFIX_TAG.length()));
                }
            }
        }
        config.set("input.prompt-hint", null);
        if (OLD_CANCEL_BUTTON.equals(config.getString("input.cancel-button"))) {
            config.set("input.cancel-button", null); // addMissing wstawi nowy domyślny
        }
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udało się zapisać messages.yml: " + e.getMessage());
        }
    }

    private String prefix() {
        return config.getString("prefix", "");
    }

    /** Podstawia oba prefixy ({@code <prefix>}, {@code <error-prefix>}) w tekście. */
    private String withPrefixTags(String text) {
        return text.replace(PREFIX_TAG, prefix()).replace(ERROR_PREFIX_TAG, config.getString("error-prefix", ""));
    }

    /**
     * Surowy tekst (fragmenty: lore, linie hologramu, prompty). Dla sekcji-wiadomości
     * zwraca jej kanał {@code message}.
     */
    public String raw(String path) {
        String text = config.isConfigurationSection(path)
                ? config.getString(path + ".message", "")
                : config.getString(path, "");
        return withPrefixTags(text);
    }

    public Component get(String path) {
        return TextUtil.parse(raw(path));
    }

    public Component get(String path, Map<String, String> placeholders) {
        return TextUtil.parse(raw(path), placeholders);
    }

    public void send(Audience audience, String path) {
        send(audience, path, Map.of());
    }

    public void send(Audience audience, String path, Map<String, String> placeholders) {
        Player player = audience instanceof Player p ? p : null;
        ConfigurationSection section = config.getConfigurationSection(path);
        if (section == null) {
            sendChatLine(audience, player, withPrefix(config.getString(path, "")), placeholders);
            return;
        }

        sendChatLine(audience, player, withPrefix(section.getString("message", "")), placeholders);
        for (String line : section.getStringList("message-list")) {
            audience.sendMessage(format(player, withPrefixTags(line), placeholders));
        }

        String actionbar = section.getString("actionbar", "");
        if (!actionbar.isEmpty()) {
            audience.sendActionBar(format(player, actionbar, placeholders));
        }

        String title = section.getString("title", "");
        String subtitle = section.getString("subtitle", "");
        if (!title.isEmpty() || !subtitle.isEmpty()) {
            String timing = !title.isEmpty() ? section.getString("time-title") : section.getString("time-subtitle");
            audience.showTitle(Title.title(
                    format(player, title, placeholders),
                    format(player, subtitle, placeholders),
                    parseTimes(timing)));
        }
    }

    private void sendChatLine(Audience audience, Player player, String line, Map<String, String> placeholders) {
        if (!line.isEmpty()) {
            audience.sendMessage(format(player, line, placeholders));
        }
    }

    private String withPrefix(String message) {
        if (message.isEmpty()) {
            return message;
        }
        boolean ownPrefix = message.contains(PREFIX_TAG) || message.contains(ERROR_PREFIX_TAG);
        return withPrefixTags(ownPrefix ? message : prefix() + message);
    }

    private Component format(Player player, String text, Map<String, String> placeholders) {
        return TextUtil.parse(placeholderApi.apply(player, text), placeholders);
    }

    /** "fade-in;stay;fade-out" w sekundach, np. "0.5;2;0.5". */
    private static Title.Times parseTimes(String raw) {
        if (raw == null || raw.isBlank()) {
            return DEFAULT_TIMES;
        }
        List<String> parts = List.of(raw.split(";"));
        if (parts.size() != 3) {
            return DEFAULT_TIMES;
        }
        try {
            return Title.Times.times(seconds(parts.get(0)), seconds(parts.get(1)), seconds(parts.get(2)));
        } catch (NumberFormatException ex) {
            return DEFAULT_TIMES;
        }
    }

    private static Duration seconds(String value) {
        return Duration.ofMillis(Math.round(Double.parseDouble(value.trim()) * 1000));
    }
}
