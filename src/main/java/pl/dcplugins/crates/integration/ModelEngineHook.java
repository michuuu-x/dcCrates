package pl.dcplugins.crates.integration;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.config.ModelEngineSettings;
import pl.dcplugins.crates.util.PluginLogger;

import java.util.List;
import java.util.function.BiConsumer;

/**
 * Jedyne wejście pluginu do ModelEngine (opcjonalna zależność). Sama nie importuje żadnej klasy
 * ModelEngine: całą pracę robi {@link ModelEngineBridge}, tworzony tylko, gdy ModelEngine działa.
 * Bez ModelEngine (albo przy jego błędzie) wszystkie metody nic nie robią i zwracają bezpieczne wartości,
 * bo model jest tylko ozdobą i nie może przerwać otwierania skrzynki.
 */
public class ModelEngineHook {

    private static final String PLUGIN_NAME = "ModelEngine";

    private final PluginLogger logger;
    private final ModelEngineBridge bridge;

    public ModelEngineHook(JavaPlugin plugin, PluginLogger logger) {
        this.logger = logger;
        this.bridge = connect(plugin);
    }

    private ModelEngineBridge connect(JavaPlugin plugin) {
        if (!Bukkit.getPluginManager().isPluginEnabled(PLUGIN_NAME)) {
            return null;
        }
        try {
            return new ModelEngineBridge(plugin);
        } catch (NoClassDefFoundError | RuntimeException error) {
            logger.warn("ModelEngine jest na serwerze, ale jego API nie pasuje - modele skrzynek wyłączone: " + error);
            return null;
        }
    }

    public boolean available() {
        return bridge != null && Bukkit.getPluginManager().isPluginEnabled(PLUGIN_NAME);
    }

    /**
     * Rejestruje nasłuch ModelEngine: {@code onModelsReloaded} po każdym (prze)ładowaniu modeli
     * (start serwera, /meg reload), {@code onClick} przy kliknięciu w hitbox modelu (gracz, klucz modelu).
     */
    public void listen(Runnable onModelsReloaded, BiConsumer<Player, String> onClick) {
        if (!available()) {
            return;
        }
        try {
            bridge.listen(onModelsReloaded, onClick);
        } catch (NoClassDefFoundError | RuntimeException error) {
            logger.warn("Nie udało się podpiąć zdarzeń ModelEngine: " + error);
        }
    }

    /** ID wszystkich modeli ModelEngine, alfabetycznie (pusta lista bez ModelEngine). */
    public List<String> modelIds() {
        if (!available()) {
            return List.of();
        }
        try {
            return bridge.modelIds();
        } catch (NoClassDefFoundError | RuntimeException error) {
            return List.of();
        }
    }

    /** Nazwy animacji modelu, alfabetycznie (pusta lista bez ModelEngine albo modelu). */
    public List<String> animationIds(String modelId) {
        if (!available()) {
            return List.of();
        }
        try {
            return bridge.animationIds(modelId);
        } catch (NoClassDefFoundError | RuntimeException error) {
            return List.of();
        }
    }

    /** Czy ModelEngine zna model o tym ID (wczytany blueprint). */
    public boolean modelExists(String modelId) {
        if (!available()) {
            return false;
        }
        try {
            return bridge.modelExists(modelId);
        } catch (NoClassDefFoundError | RuntimeException error) {
            return false;
        }
    }

    /** Stawia model pod kluczem {@code key}; false, gdy ModelEngine nie działa lub modelu nie ma. */
    public boolean spawn(String key, Location location, String modelId, float yaw, ModelEngineSettings settings) {
        if (!available()) {
            return false;
        }
        try {
            return bridge.spawn(key, location, modelId, yaw, settings);
        } catch (NoClassDefFoundError | RuntimeException error) {
            logger.warn("Nie udało się postawić modelu ModelEngine '" + modelId + "': " + error);
            return false;
        }
    }

    /** Animacja otwarcia modelu o danym kluczu (nic, gdy modelu lub animacji nie ma). */
    public void playOpen(String key, ModelEngineSettings settings) {
        if (!available()) {
            return;
        }
        try {
            bridge.playOpen(key, settings);
        } catch (NoClassDefFoundError | RuntimeException error) {
            logger.debug("Nie udało się odtworzyć animacji otwarcia modelu: " + error);
        }
    }

    public void remove(String key) {
        if (bridge == null) {
            return;
        }
        try {
            bridge.remove(key);
        } catch (NoClassDefFoundError | RuntimeException error) {
            // ModelEngine już wyłączony - jego modele i tak zniknęły
        }
    }

    public void removeAll() {
        if (bridge == null) {
            return;
        }
        try {
            bridge.removeAll();
        } catch (NoClassDefFoundError | RuntimeException error) {
            // ModelEngine już wyłączony - jego modele i tak zniknęły
        }
    }
}
