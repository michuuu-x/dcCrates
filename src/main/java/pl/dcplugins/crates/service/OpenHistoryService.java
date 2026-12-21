package pl.dcplugins.crates.service;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.util.PluginLogger;
import pl.dcplugins.crates.util.TextUtil;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Historia otwarć: każda wydana nagroda zapisana w konsoli ({@code history.console}) i/lub w pliku
 * ({@code history.file}, {@code history.file-name}) z datą wg {@code history.date-format}. Plik jest
 * dopisywany asynchronicznie, w kolejności zdarzeń.
 */
public class OpenHistoryService {

    private static final String DEFAULT_DATE_FORMAT = "yyyy-MM-dd HH:mm:ss";

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final PluginLogger logger;
    private final Object fileLock = new Object();

    public OpenHistoryService(JavaPlugin plugin, ConfigManager config, PluginLogger logger) {
        this.plugin = plugin;
        this.config = config;
        this.logger = logger;
    }

    /** Zapisuje wydanie nagrody z danej skrzynki. */
    public void log(Player player, Crate crate, CrateReward reward) {
        boolean console = config.isHistoryConsole();
        boolean file = config.isHistoryFile();
        if (!console && !file) return;

        String line = player.getName() + " (" + player.getUniqueId() + ") opened " + crate.getId()
                + " and received " + reward.getId() + " [" + plain(reward.getDisplayName()) + "]";
        if (console) {
            logger.info("[History] " + line);
        }
        if (file) {
            String entry = "[" + now() + "] " + line + System.lineSeparator();
            plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> append(entry));
        }
    }

    private String now() {
        try {
            return LocalDateTime.now().format(DateTimeFormatter.ofPattern(config.getHistoryDateFormat()));
        } catch (IllegalArgumentException e) {
            return LocalDateTime.now().format(DateTimeFormatter.ofPattern(DEFAULT_DATE_FORMAT));
        }
    }

    private void append(String entry) {
        File target = new File(plugin.getDataFolder(), config.getHistoryFileName());
        synchronized (fileLock) {
            try {
                Files.writeString(target.toPath(), entry, StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                logger.warn("Nie udało się zapisać historii otwarć do " + target.getName() + ": " + e.getMessage());
            }
        }
    }

    private static String plain(String miniMessage) {
        return PlainTextComponentSerializer.plainText().serialize(TextUtil.parse(miniMessage));
    }
}
