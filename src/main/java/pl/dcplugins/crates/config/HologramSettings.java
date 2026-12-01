package pl.dcplugins.crates.config;

import org.bukkit.Color;
import org.bukkit.block.BlockFace;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Vector;

import java.util.Locale;

/**
 * Wygląd hologramu (TextDisplay) wczytany z sekcji "hologram" w config.yml.
 * Nieprawidłowe wartości enumów/koloru wracają do wartości domyślnych.
 *
 * @param background  null = domyślne tło vanilla ("default"), inaczej kolor ARGB
 */
public record HologramSettings(
        boolean enabled,
        double lineSpacing,
        Color background,
        boolean shadow,
        boolean seeThrough,
        float scale,
        Vector offset,
        BlockFace facing,
        Display.Billboard billboard,
        TextDisplay.TextAlignment alignment,
        double visibilityDistance,
        int updateIntervalTicks
) {

    /** Odległość widzenia encji przy viewRange = 1.0 (vanilla). */
    private static final double VANILLA_VIEW_DISTANCE = 64.0;

    public static HologramSettings from(ConfigurationSection section) {
        ConfigurationSection s = section != null ? section : new MemoryConfiguration();
        return new HologramSettings(
                s.getBoolean("enabled", true),
                s.getDouble("line-spacing", 0.28),
                parseBackground(s.getString("background", "transparent")),
                s.getBoolean("shadow", true),
                s.getBoolean("see-through", false),
                (float) s.getDouble("scale", 1.0),
                new Vector(s.getDouble("offset.x", 0.0), s.getDouble("offset.y", 1.6), s.getDouble("offset.z", 0.0)),
                parseFacing(s.getString("facing", "NORTH")),
                parseEnum(Display.Billboard.class, s.getString("billboard-type"), Display.Billboard.CENTER),
                parseEnum(TextDisplay.TextAlignment.class, s.getString("alignment"), TextDisplay.TextAlignment.CENTER),
                s.getDouble("visibility-distance", 10),
                Math.max(1, s.getInt("update-interval-ticks", 20))
        );
    }

    /** Mnożnik {@link Display#setViewRange(float)} odpowiadający visibility-distance w blokach. */
    public float viewRange() {
        return (float) (visibilityDistance / VANILLA_VIEW_DISTANCE);
    }

    private static Color parseBackground(String raw) {
        if (raw == null || raw.equalsIgnoreCase("transparent")) {
            return Color.fromARGB(0, 0, 0, 0);
        }
        if (raw.equalsIgnoreCase("default")) {
            return null;
        }
        String hex = raw.startsWith("#") ? raw.substring(1) : raw;
        try {
            long value = Long.parseLong(hex, 16);
            if (hex.length() <= 6) {
                value |= 0xFF000000L; // brak kanału alfa = pełne krycie
            }
            return Color.fromARGB((int) value);
        } catch (NumberFormatException ex) {
            return Color.fromARGB(0, 0, 0, 0);
        }
    }

    private static BlockFace parseFacing(String raw) {
        BlockFace face = parseEnum(BlockFace.class, raw, BlockFace.NORTH);
        return switch (face) {
            case NORTH, EAST, SOUTH, WEST -> face;
            default -> BlockFace.NORTH;
        };
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String raw, E fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Enum.valueOf(type, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
