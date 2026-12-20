package pl.dcplugins.crates.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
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
import pl.dcplugins.crates.integration.PlaceholderApiHook;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateLocation;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Hologramy (encje TextDisplay) nad fizycznymi blokami skrzynek - jedna encja na linię.
 * Wygląd pochodzi w całości z sekcji "hologram" w config.yml ({@link HologramSettings}),
 * a tekst (z placeholderami PlaceholderAPI) odświeża się co {@code update-interval-ticks}.
 */
public class HologramManager {

    /** Promień (w blokach) szukania osieroconych encji wokół miejsca hologramu. */
    private static final double ORPHAN_SEARCH_RADIUS = 1.5;

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final MessagesManager messages;
    private final CrateService crateService;
    private final PlaceholderApiHook placeholderApi;

    private final Map<String, List<HologramLine>> hologramsByLocation = new HashMap<>();
    private BukkitTask refreshTask;

    public HologramManager(JavaPlugin plugin, ConfigManager configManager, MessagesManager messages,
                           CrateService crateService, PlaceholderApiHook placeholderApi) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.messages = messages;
        this.crateService = crateService;
        this.placeholderApi = placeholderApi;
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
        List<HologramLine> lines = new ArrayList<>();
        for (int index = 0; index < textLines.size(); index++) {
            String raw = textLines.get(index);
            double lift = (textLines.size() - 1 - index) * settings.lineSpacing();
            Location loc = anchor.clone().add(0, lift, 0);
            TextDisplay display = base.getWorld().spawn(loc, TextDisplay.class, d -> {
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
     * Usuwa hologram danej lokalizacji: encje z mapy oraz "osierocone" TextDisplay wokół bloku
     * (gdyby mapa rozjechała się ze światem, np. po natywnym /reload lub crashu).
     */
    public void remove(CrateLocation crateLocation) {
        List<HologramLine> existing = hologramsByLocation.remove(crateLocation.key());
        if (existing != null) {
            existing.forEach(line -> removeEntity(line.display()));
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
    }

    private static void removeEntity(TextDisplay display) {
        if (display != null && !display.isDead()) {
            display.remove();
        }
    }

    /** Co update-interval-ticks odświeża tekst linii (placeholdery PlaceholderAPI). */
    public void startAutoRefresh() {
        stopAutoRefresh();
        int interval = configManager.getHologramSettings().updateIntervalTicks();
        refreshTask = Bukkit.getScheduler().runTaskTimer(plugin, this::refreshTexts, interval, interval);
    }

    private void refreshTexts() {
        for (List<HologramLine> lines : hologramsByLocation.values()) {
            for (HologramLine line : lines) {
                if (line.display().isValid() && line.raw().indexOf('%') >= 0) {
                    line.display().text(TextUtil.parse(placeholderApi.apply(null, line.raw())));
                }
            }
        }
    }

    public void stopAutoRefresh() {
        if (refreshTask != null) {
            refreshTask.cancel();
            refreshTask = null;
        }
    }

    private record HologramLine(TextDisplay display, String raw) {
    }
}
