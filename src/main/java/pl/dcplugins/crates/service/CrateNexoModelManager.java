package pl.dcplugins.crates.service;

import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import org.bukkit.util.Transformation;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.NexoModelSettings;
import pl.dcplugins.crates.integration.NexoHook;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateLocation;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Modele Nexo na fizycznych blokach skrzynek: przedmiot Nexo (ID ustawione w edytorze skrzynki) pokazany
 * encją ItemDisplay. Encje nie są zapisywane w świecie - co {@code check-interval-ticks} model jest
 * stawiany w załadowanych chunkach (także po wczytaniu przedmiotów przez Nexo, które dzieje się po starcie)
 * i znika razem z chunkiem. Wygląd w sekcji "nexo-model" w config.yml. Bez Nexo nic nie robi.
 */
public class CrateNexoModelManager {

    /** Postawiony model: encja i to, z czego powstała (zmiana = postawienie od nowa). */
    private record Shown(ItemDisplay display, String nexoId, int yaw) {
    }

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final CrateService crateService;
    private final NexoHook nexo;
    private final Map<String, Shown> shown = new HashMap<>();
    private NexoModelSettings settings;
    private BukkitTask task;

    public CrateNexoModelManager(JavaPlugin plugin, ConfigManager configManager, CrateService crateService,
                                 NexoHook nexo) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.crateService = crateService;
        this.nexo = nexo;
    }

    public boolean available() {
        return nexo.available();
    }

    /** ID przedmiotów Nexo do wyboru w edytorze skrzynki. */
    public List<String> modelIds() {
        return nexo.itemIds();
    }

    /** Przedmiot Nexo (ikona na liście modeli) albo {@code null}. */
    public ItemStack item(String id) {
        return nexo.item(id);
    }

    /**
     * Ikona skrzyni w menu: przedmiot Nexo jej modelu, a bez modelu (albo bez Nexo) materiał bloku - przy
     * modelu Nexo to zwykle ukryty blok ({@code nexo-model.hidden-block}, np. bariera).
     */
    public ItemStack icon(Crate crate) {
        ItemStack model = crate.getNexoModelId() != null ? nexo.item(crate.getNexoModelId()) : null;
        if (model == null) return ItemStack.of(crate.getBlockMaterial());
        model.setAmount(1);
        return model;
    }

    /** ID przedmiotu Nexo albo {@code null} (zwykły przedmiot lub brak Nexo). */
    public String idOf(ItemStack item) {
        return nexo.idOf(item);
    }

    public NexoModelSettings settings() {
        return settings != null ? settings : configManager.getNexoModelSettings();
    }

    /** Start (i restart po przeładowaniu configu): nowe ustawienia, modele stawiane od nowa. */
    public void start() {
        stop();
        settings = configManager.getNexoModelSettings();
        if (!settings.enabled()) return;
        task = plugin.getServer().getScheduler().runTaskTimer(plugin, this::update, 1, settings.checkIntervalTicks());
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        shown.values().forEach(entry -> removeDisplay(entry.display()));
        shown.clear();
    }

    /** Po zmianie modelu w edytorze: modele tej skrzynki stawiane od razu od nowa. */
    public void refreshCrate(String crateId) {
        if (task == null) return;
        Set<String> keys = new HashSet<>();
        for (CrateLocation location : crateService.getLocationsForCrate(crateId)) {
            keys.add(location.key());
        }
        shown.keySet().removeIf(key -> {
            if (!keys.contains(key)) return false;
            removeDisplay(shown.get(key).display());
            return true;
        });
        update();
    }

    private void update() {
        Set<String> active = new HashSet<>();
        boolean nexoReady = nexo.available();
        for (CrateLocation location : crateService.getAllLocations()) {
            Crate crate = crateService.get(location.getCrateId());
            if (!nexoReady || crate == null || crate.getNexoModelId() == null) continue;
            Location base = crateService.toBukkitLocation(location);
            if (base == null || base.getWorld() == null
                    || !base.getWorld().isChunkLoaded(base.getBlockX() >> 4, base.getBlockZ() >> 4)) continue;
            active.add(location.key());

            Shown current = shown.get(location.key());
            if (current != null && current.display().isValid()
                    && current.nexoId().equals(crate.getNexoModelId()) && current.yaw() == crate.getNexoModelYaw()) {
                continue;
            }
            if (current != null) removeDisplay(current.display());
            shown.remove(location.key());
            // Przedmioty Nexo wczytują się po starcie serwera - do tego czasu model czeka na kolejną próbę
            ItemStack item = nexo.item(crate.getNexoModelId());
            if (item == null) continue;
            shown.put(location.key(), new Shown(spawn(base, item, crate.getNexoModelYaw()),
                    crate.getNexoModelId(), crate.getNexoModelYaw()));
        }
        // Modele skrzynek bez modelu, usuniętych bloków i niezaładowanych chunków znikają
        Iterator<Map.Entry<String, Shown>> it = shown.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, Shown> entry = it.next();
            if (!active.contains(entry.getKey())) {
                removeDisplay(entry.getValue().display());
                it.remove();
            }
        }
    }

    private ItemDisplay spawn(Location base, ItemStack item, int yaw) {
        Location spot = base.clone().add(settings.offset());
        spot.setYaw(yaw);
        spot.setPitch(0);
        float scale = settings.scale();
        return Objects.requireNonNull(spot.getWorld()).spawn(spot, ItemDisplay.class, display -> {
            display.setItemStack(item);
            display.setItemDisplayTransform(settings.transform());
            display.setViewRange(settings.viewRange());
            display.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(),
                    new Vector3f(scale, scale, scale), new AxisAngle4f()));
            display.setPersistent(false);
        });
    }

    private static void removeDisplay(ItemDisplay display) {
        if (display.isValid()) display.remove();
    }
}
