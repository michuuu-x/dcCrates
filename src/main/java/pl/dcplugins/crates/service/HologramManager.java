package pl.dcplugins.crates.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.HologramSettings;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.integration.PacketEventsHook;
import pl.dcplugins.crates.integration.PlaceholderApiHook;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateLocation;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Hologramy nad blokami skrzynek, jedna linia = jeden TextDisplay. Dwa tryby ({@code hologram.mode}):
 * <ul>
 *     <li>{@code entity} - prawdziwe encje TextDisplay, placeholdery PAPI wspólne dla wszystkich,</li>
 *     <li>{@code packet} - TextDisplay wysyłane pakietami PacketEvents osobno każdemu graczowi w zasięgu
 *     ({@code visibility-distance}), z jego własnymi placeholderami PAPI.</li>
 * </ul>
 * {@code auto} wybiera pakiety, gdy PacketEvents jest na serwerze. Wygląd z sekcji "hologram" w config.yml,
 * tekst odświeżany co {@code update-interval-ticks}.
 */
public class HologramManager {

    /** Promień (w blokach) szukania osieroconych encji wokół miejsca hologramu. */
    private static final double ORPHAN_SEARCH_RADIUS = 1.5;

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final MessagesManager messages;
    private final CrateService crateService;
    private final PlaceholderApiHook placeholderApi;
    private final PacketEventsHook packets;

    private final Map<String, List<HologramLine>> hologramsByLocation = new HashMap<>();
    private final Map<String, PacketHologram> packetHolograms = new HashMap<>();
    private BukkitTask refreshTask;

    public HologramManager(JavaPlugin plugin, ConfigManager configManager, MessagesManager messages,
                           CrateService crateService, PlaceholderApiHook placeholderApi, PacketEventsHook packets) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.messages = messages;
        this.crateService = crateService;
        this.placeholderApi = placeholderApi;
        this.packets = packets;
    }

    /** Czy hologramy są wysyłane pakietami (packet / auto z PacketEvents; bez PacketEvents zawsze encje). */
    public boolean usesPackets() {
        return !"entity".equals(configManager.getHologramMode()) && packets.available();
    }

    public void spawnAll() {
        for (CrateLocation location : crateService.getAllLocations()) {
            spawn(location);
        }
    }

    public void spawn(CrateLocation crateLocation) {
        HologramSettings settings = configManager.getHologramSettings();
        remove(crateLocation);
        if (!settings.enabled()) {
            return;
        }
        Location base = crateService.toBukkitLocation(crateLocation);
        Crate crate = crateService.get(crateLocation.getCrateId());
        if (base == null || base.getWorld() == null || crate == null || !crate.isHologramEnabled()) {
            return;
        }

        List<String> textLines = crate.getHologramLines();
        if (textLines == null || textLines.isEmpty()) {
            String titleLine = messages.raw("hologram.line-title").replace("<crate_name>", crate.getDisplayName());
            textLines = List.of(titleLine, messages.raw("hologram.line-hint"));
        }

        Location anchor = anchor(base, offsetFor(crate), settings);
        List<Location> positions = new ArrayList<>();
        for (int index = 0; index < textLines.size(); index++) {
            double lift = (textLines.size() - 1 - index) * settings.lineSpacing();
            positions.add(anchor.clone().add(0, lift, 0));
        }

        if (usesPackets()) {
            List<Integer> ids = new ArrayList<>();
            positions.forEach(position -> ids.add(packets.nextEntityId()));
            PacketHologram hologram = new PacketHologram(anchor, List.copyOf(textLines), positions, ids, new HashMap<>());
            packetHolograms.put(crateLocation.key(), hologram);
            updateViewers(hologram, settings);
            return;
        }

        List<HologramLine> lines = new ArrayList<>();
        for (int index = 0; index < textLines.size(); index++) {
            String raw = textLines.get(index);
            TextDisplay display = base.getWorld().spawn(positions.get(index), TextDisplay.class, d -> {
                applySettings(d, settings);
                d.text(TextUtil.parse(placeholderApi.apply(null, raw)));
                d.setPersistent(true);
            });
            lines.add(new HologramLine(display, raw));
        }
        hologramsByLocation.put(crateLocation.key(), lines);
    }

    /** Przesunięcie hologramu skrzynki: jej własne z edytora albo hologram.offset z config.yml. */
    public Vector offsetFor(Crate crate) {
        Vector own = crate == null ? null : crate.getHologramOffset();
        return own != null ? own : configManager.getHologramSettings().offset().clone();
    }

    /** Odświeża hologramy na wszystkich blokach danej skrzynki (np. po zmianie offsetu w edytorze). */
    public void respawnCrate(String crateId) {
        for (CrateLocation location : crateService.getLocationsForCrate(crateId)) {
            spawn(location);
        }
    }

    private static Location anchor(Location base, Vector offset, HologramSettings settings) {
        Location anchor = base.clone().add(offset);
        BlockFace facing = settings.facing();
        anchor.setDirection(new Vector(facing.getModX(), 0, facing.getModZ()));
        return anchor;
    }

    private static void applySettings(TextDisplay display, HologramSettings settings) {
        display.setBillboard(settings.billboard());
        display.setAlignment(settings.alignment());
        display.setShadowed(settings.shadow());
        display.setSeeThrough(settings.seeThrough());
        display.setViewRange(settings.viewRange());
        if (settings.background() == null) {
            display.setDefaultBackground(true);
        } else {
            display.setDefaultBackground(false);
            display.setBackgroundColor(settings.background());
        }
        float scale = settings.scale();
        display.setTransformation(new Transformation(
                new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f()));
    }

    /**
     * Usuwa hologram danej lokalizacji: encje z mapy, pakiety u graczy oraz "osierocone" TextDisplay wokół
     * bloku (gdyby mapa rozjechała się ze światem, np. po natywnym /reload lub crashu).
     */
    public void remove(CrateLocation crateLocation) {
        List<HologramLine> existing = hologramsByLocation.remove(crateLocation.key());
        if (existing != null) {
            existing.forEach(line -> removeEntity(line.display()));
        }
        PacketHologram packetHologram = packetHolograms.remove(crateLocation.key());
        if (packetHologram != null) {
            hideFromAll(packetHologram);
        }

        Location base = crateService.toBukkitLocation(crateLocation);
        if (base == null || base.getWorld() == null) {
            return;
        }
        Location searchCenter = base.clone().add(offsetFor(crateService.get(crateLocation.getCrateId())));
        for (Entity entity : base.getWorld().getNearbyEntities(searchCenter,
                ORPHAN_SEARCH_RADIUS, ORPHAN_SEARCH_RADIUS, ORPHAN_SEARCH_RADIUS)) {
            if (entity instanceof TextDisplay display) {
                removeEntity(display);
            }
        }
    }

    public void removeAll() {
        for (List<HologramLine> lines : hologramsByLocation.values()) {
            lines.forEach(line -> removeEntity(line.display()));
        }
        hologramsByLocation.clear();
        packetHolograms.values().forEach(this::hideFromAll);
        packetHolograms.clear();
    }

    private static void removeEntity(TextDisplay display) {
        if (display != null && !display.isDead()) {
            display.remove();
        }
    }

    /** Co update-interval-ticks odświeża tekst linii (placeholdery PAPI) i graczy w zasięgu hologramów pakietowych. */
    public void startAutoRefresh() {
        stopAutoRefresh();
        int interval = configManager.getHologramSettings().updateIntervalTicks();
        refreshTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refresh, interval, interval);
    }

    private void refresh() {
        for (List<HologramLine> lines : hologramsByLocation.values()) {
            for (HologramLine line : lines) {
                if (line.display().isValid() && line.raw().indexOf('%') >= 0) {
                    line.display().text(TextUtil.parse(placeholderApi.apply(null, line.raw())));
                }
            }
        }
        if (!packetHolograms.isEmpty()) {
            HologramSettings settings = configManager.getHologramSettings();
            packetHolograms.values().forEach(hologram -> updateViewers(hologram, settings));
        }
    }

    /**
     * Pokazuje hologram pakietowy graczom, którzy weszli w zasięg (także po ponownym wejściu na serwer),
     * chowa go tym, którzy z niego wyszli, a reszcie odświeża tekst z ich placeholderami.
     */
    private void updateViewers(PacketHologram hologram, HologramSettings settings) {
        double maxDistance = settings.visibilityDistance() * settings.visibilityDistance();
        for (Player player : Bukkit.getOnlinePlayers()) {
            boolean inRange = player.getWorld().equals(hologram.anchor().getWorld())
                    && player.getLocation().distanceSquared(hologram.anchor()) <= maxDistance;
            Player shown = hologram.viewers().get(player.getUniqueId());
            if (!inRange) {
                if (shown != null) {
                    hologram.viewers().remove(player.getUniqueId());
                    packets.destroy(player, hologram.ids());
                }
                continue;
            }
            if (shown != player) {
                hologram.viewers().put(player.getUniqueId(), player);
                for (int i = 0; i < hologram.ids().size(); i++) {
                    packets.spawnText(player, hologram.ids().get(i), hologram.positions().get(i),
                            text(player, hologram.lines().get(i)), settings);
                }
            } else {
                for (int i = 0; i < hologram.ids().size(); i++) {
                    if (hologram.lines().get(i).indexOf('%') >= 0) {
                        packets.updateText(player, hologram.ids().get(i), text(player, hologram.lines().get(i)), settings);
                    }
                }
            }
        }
        // Gracze, którzy wyszli z serwera - po ponownym wejściu dostaną hologram od nowa
        Iterator<Map.Entry<UUID, Player>> iterator = hologram.viewers().entrySet().iterator();
        while (iterator.hasNext()) {
            if (!iterator.next().getValue().isOnline()) iterator.remove();
        }
    }

    private void hideFromAll(PacketHologram hologram) {
        for (Player viewer : hologram.viewers().values()) {
            if (viewer.isOnline()) packets.destroy(viewer, hologram.ids());
        }
        hologram.viewers().clear();
    }

    private net.kyori.adventure.text.Component text(Player player, String raw) {
        return TextUtil.parse(placeholderApi.apply(player, raw));
    }

    public void stopAutoRefresh() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
    }

    private record HologramLine(TextDisplay display, String raw) {
    }

    /** Hologram wysyłany pakietami: linie, ich pozycje i ID encji oraz gracze, którzy go teraz widzą. */
    private record PacketHologram(Location anchor, List<String> lines, List<Location> positions, List<Integer> ids,
                                  Map<UUID, Player> viewers) {
    }
}
