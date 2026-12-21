package pl.dcplugins.crates.integration;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import pl.dcplugins.crates.config.HologramSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Jedyne wejście pluginu do PacketEvents (opcjonalna zależność): hologramy TextDisplay wysyłane pakietami,
 * osobno dla każdego gracza (z jego placeholderami PlaceholderAPI) - bez prawdziwych encji w świecie.
 * Klasy PacketEvents są dotykane tylko w {@link Bridge}; bez PacketEvents {@link #available()} = false.
 */
public class PacketEventsHook {

    public static final String PLUGIN_NAME = "packetevents";
    /** Pierwsze ID encji pakietowych - daleko od ID nadawanych przez serwer. */
    private static final int FIRST_ENTITY_ID = 1_500_000_000;

    private final AtomicInteger nextEntityId = new AtomicInteger(FIRST_ENTITY_ID);

    public boolean available() {
        if (!Bukkit.getPluginManager().isPluginEnabled(PLUGIN_NAME)) return false;
        try {
            return Bridge.ready();
        } catch (RuntimeException | LinkageError e) {
            return false;
        }
    }

    /** Nowe ID encji pakietowej. */
    public int nextEntityId() {
        return nextEntityId.getAndIncrement();
    }

    /** Pokazuje graczowi TextDisplay o danym ID w miejscu {@code location} (z jej obrotem). */
    public void spawnText(Player viewer, int entityId, Location location, Component text, HologramSettings settings) {
        try {
            Bridge.spawn(viewer, entityId, location);
            Bridge.metadata(viewer, entityId, text, settings);
        } catch (RuntimeException | LinkageError ignored) {
            // PacketEvents wyłączony albo niezgodny - hologram po prostu się nie pokaże
        }
    }

    /** Zmienia tekst TextDisplay pokazanego graczowi. */
    public void updateText(Player viewer, int entityId, Component text, HologramSettings settings) {
        try {
            Bridge.metadata(viewer, entityId, text, settings);
        } catch (RuntimeException | LinkageError ignored) {
            // jak wyżej
        }
    }

    /** Usuwa graczowi encje pakietowe. */
    public void destroy(Player viewer, List<Integer> entityIds) {
        if (entityIds.isEmpty()) return;
        try {
            Bridge.destroy(viewer, entityIds.stream().mapToInt(Integer::intValue).toArray());
        } catch (RuntimeException | LinkageError ignored) {
            // jak wyżej
        }
    }

    /** Wersja PacketEvents do logu "Detected". */
    public String version() {
        var plugin = Bukkit.getPluginManager().getPlugin(PLUGIN_NAME);
        return plugin == null ? "?" : plugin.getPluginMeta().getVersion();
    }

    /** Jedyne miejsce, które używa klas PacketEvents. */
    private static final class Bridge {

        // Indeksy danych encji TextDisplay (Display + TextDisplay)
        private static final int SCALE = 12;
        private static final int BILLBOARD = 15;
        private static final int VIEW_RANGE = 17;
        private static final int TEXT = 23;
        private static final int LINE_WIDTH = 24;
        private static final int BACKGROUND = 25;
        private static final int FLAGS = 27;
        private static final int DEFAULT_LINE_WIDTH = 200;
        private static final byte FLAG_SHADOW = 0x01;
        private static final byte FLAG_SEE_THROUGH = 0x02;
        private static final byte FLAG_DEFAULT_BACKGROUND = 0x04;
        private static final byte FLAG_ALIGN_LEFT = 0x08;
        private static final byte FLAG_ALIGN_RIGHT = 0x10;

        private Bridge() {
        }

        static boolean ready() {
            return com.github.retrooper.packetevents.PacketEvents.getAPI() != null
                    && com.github.retrooper.packetevents.PacketEvents.getAPI().isInitialized();
        }

        static void spawn(Player viewer, int entityId, Location location) {
            var position = new com.github.retrooper.packetevents.protocol.world.Location(
                    location.getX(), location.getY(), location.getZ(), location.getYaw(), location.getPitch());
            var packet = new com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerSpawnEntity(
                    entityId, UUID.randomUUID(),
                    com.github.retrooper.packetevents.protocol.entity.type.EntityTypes.TEXT_DISPLAY,
                    position, location.getYaw(), 0, null);
            send(viewer, packet);
        }

        static void metadata(Player viewer, int entityId, Component text, HologramSettings settings) {
            float scale = settings.scale();
            List<com.github.retrooper.packetevents.protocol.entity.data.EntityData<?>> data = new ArrayList<>();
            data.add(new com.github.retrooper.packetevents.protocol.entity.data.EntityData<>(SCALE,
                    com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes.VECTOR3F,
                    new com.github.retrooper.packetevents.util.Vector3f(scale, scale, scale)));
            data.add(new com.github.retrooper.packetevents.protocol.entity.data.EntityData<>(BILLBOARD,
                    com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes.BYTE, billboard(settings)));
            data.add(new com.github.retrooper.packetevents.protocol.entity.data.EntityData<>(VIEW_RANGE,
                    com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes.FLOAT, settings.viewRange()));
            data.add(new com.github.retrooper.packetevents.protocol.entity.data.EntityData<>(TEXT,
                    com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes.ADV_COMPONENT, text));
            data.add(new com.github.retrooper.packetevents.protocol.entity.data.EntityData<>(LINE_WIDTH,
                    com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes.INT, DEFAULT_LINE_WIDTH));
            data.add(new com.github.retrooper.packetevents.protocol.entity.data.EntityData<>(BACKGROUND,
                    com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes.INT, background(settings.background())));
            data.add(new com.github.retrooper.packetevents.protocol.entity.data.EntityData<>(FLAGS,
                    com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes.BYTE, flags(settings)));
            send(viewer, new com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerEntityMetadata(entityId, data));
        }

        static void destroy(Player viewer, int[] entityIds) {
            send(viewer, new com.github.retrooper.packetevents.wrapper.play.server.WrapperPlayServerDestroyEntities(entityIds));
        }

        private static void send(Player viewer, com.github.retrooper.packetevents.wrapper.PacketWrapper<?> packet) {
            com.github.retrooper.packetevents.PacketEvents.getAPI().getPlayerManager().sendPacket(viewer, packet);
        }

        private static byte billboard(HologramSettings settings) {
            return switch (settings.billboard()) {
                case FIXED -> 0;
                case VERTICAL -> 1;
                case HORIZONTAL -> 2;
                case CENTER -> 3;
            };
        }

        private static int background(Color color) {
            return color == null ? 0 : color.asARGB();
        }

        private static byte flags(HologramSettings settings) {
            int flags = 0;
            if (settings.shadow()) flags |= FLAG_SHADOW;
            if (settings.seeThrough()) flags |= FLAG_SEE_THROUGH;
            if (settings.background() == null) flags |= FLAG_DEFAULT_BACKGROUND;
            switch (settings.alignment()) {
                case LEFT -> flags |= FLAG_ALIGN_LEFT;
                case RIGHT -> flags |= FLAG_ALIGN_RIGHT;
                default -> { }
            }
            return (byte) flags;
        }
    }
}
