package pl.dcplugins.crates.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;

import java.util.logging.Logger;

/**
 * Logger pluginu z poziomami włączanymi w config.yml: {@code logging.info}, {@code logging.debug},
 * {@code logging.warn}. Komunikaty konsoli są celowo w Javie, nie w plikach .yml.
 */
public class PluginLogger {

    private static final String DEBUG_PREFIX = "[DEBUG] ";

    private final Logger logger;
    private final ComponentLogger componentLogger;
    private boolean infoEnabled = true;
    private boolean debugEnabled;
    private boolean warnEnabled = true;

    public PluginLogger(Logger logger, ComponentLogger componentLogger) {
        this.logger = logger;
        this.componentLogger = componentLogger;
    }

    public void setLevels(boolean info, boolean debug, boolean warn) {
        this.infoEnabled = info;
        this.debugEnabled = debug;
        this.warnEnabled = warn;
    }

    public void debug(String message) {
        if (debugEnabled) {
            logger.info(DEBUG_PREFIX + message);
        }
    }

    public void info(String message) {
        if (infoEnabled) {
            logger.info(message);
        }
    }

    /** Kolorowa linia INFO (Adventure Component) - ukrywana tak samo jak {@link #info(String)}. */
    public void info(Component message) {
        if (infoEnabled) {
            componentLogger.info(message);
        }
    }

    public void warn(String message) {
        if (warnEnabled) {
            logger.warning(message);
        }
    }
}
