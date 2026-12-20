package pl.dcplugins.crates.service;

import org.bukkit.Location;
import org.bukkit.block.Block;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.ModelEngineSettings;
import pl.dcplugins.crates.integration.ModelEngineHook;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateLocation;
import pl.dcplugins.crates.util.PluginLogger;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Modele ModelEngine na fizycznych blokach skrzynek: jeden model na powiązany blok, o ID ustawionym
 * w edytorze skrzynki. Model gra w kółko animację bezczynności, a przy otwarciu - animację otwarcia
 * (nazwy i reszta wyglądu w sekcji "modelengine" w config.yml). Bez ModelEngine nic nie robi.
 */
public class CrateModelManager {

    private final ConfigManager configManager;
    private final CrateService crateService;
    private final ModelEngineHook modelEngine;
    private final PluginLogger logger;
    /** Klucze lokalizacji, na których stoi model. */
    private final Set<String> spawned = new HashSet<>();

    public CrateModelManager(ConfigManager configManager, CrateService crateService, ModelEngineHook modelEngine,
                             PluginLogger logger) {
        this.configManager = configManager;
        this.crateService = crateService;
        this.modelEngine = modelEngine;
        this.logger = logger;
    }

    public boolean available() {
        return modelEngine.available();
    }

    public boolean modelExists(String modelId) {
        return modelEngine.modelExists(modelId);
    }

    /** ID modeli do wyboru w edytorze skrzynki. */
    public List<String> modelIds() {
        return modelEngine.modelIds();
    }

    public void spawnAll() {
        for (CrateLocation location : crateService.getAllLocations()) {
            spawn(location);
        }
    }

    /** Stawia (lub odświeża) model na danym bloku skrzynki; usuwa go, gdy skrzynka nie ma modelu. */
    public void spawn(CrateLocation crateLocation) {
        remove(crateLocation);
        ModelEngineSettings settings = configManager.getModelEngineSettings();
        Crate crate = crateService.get(crateLocation.getCrateId());
        if (!settings.enabled() || !modelEngine.available() || crate == null || crate.getModelId() == null) {
            return;
        }
        Location base = crateService.toBukkitLocation(crateLocation);
        if (base == null || base.getWorld() == null) {
            return;
        }
        if (!modelEngine.modelExists(crate.getModelId())) {
            logger.warn("Skrzynka '" + crate.getId() + "' ma model ModelEngine '" + crate.getModelId()
                    + "', którego ModelEngine nie zna - model pominięty.");
            return;
        }
        Location spot = base.add(settings.offset());
        if (modelEngine.spawn(crateLocation.key(), spot, crate.getModelId(), crate.getModelYaw(), settingsFor(crate))) {
            spawned.add(crateLocation.key());
        }
    }

    /** Odświeża modele na wszystkich blokach danej skrzynki (np. po zmianie modelu w edytorze). */
    public void respawnCrate(String crateId) {
        for (CrateLocation location : crateService.getLocationsForCrate(crateId)) {
            spawn(location);
        }
    }

    public void remove(CrateLocation crateLocation) {
        if (spawned.remove(crateLocation.key())) {
            modelEngine.remove(crateLocation.key());
        }
    }

    public void removeAll() {
        modelEngine.removeAll();
        spawned.clear();
    }

    /** Animacja otwarcia modelu stojącego na danym bloku (nic, gdy go tam nie ma). */
    public void playOpen(Block block) {
        CrateLocation location = crateService.getLocation(block);
        if (location != null && spawned.contains(location.key())) {
            modelEngine.playOpen(location.key(), settingsFor(crateService.get(location.getCrateId())));
        }
    }

    /** Nazwy animacji modelu, do wyboru w edytorze skrzynki. */
    public List<String> animationIds(String modelId) {
        return modelEngine.animationIds(modelId);
    }

    /** Ustawienia z config.yml z animacjami wybranymi dla tej skrzynki (jeśli są). */
    public ModelEngineSettings settingsFor(Crate crate) {
        ModelEngineSettings settings = configManager.getModelEngineSettings();
        return crate == null ? settings
                : settings.withAnimations(crate.getModelIdleAnimation(), crate.getModelOpenAnimation());
    }
}
