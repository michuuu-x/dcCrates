package pl.dcplugins.crates.integration;

import com.ticxo.modelengine.api.ModelEngineAPI;
import com.ticxo.modelengine.api.entity.BaseEntity;
import com.ticxo.modelengine.api.entity.Dummy;
import com.ticxo.modelengine.api.events.BaseEntityInteractEvent;
import com.ticxo.modelengine.api.events.ModelRegistrationEvent;
import com.ticxo.modelengine.api.generator.ModelGenerator;
import com.ticxo.modelengine.api.model.ActiveModel;
import com.ticxo.modelengine.api.model.ModeledEntity;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.config.ModelEngineSettings;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * Właściwe wywołania API ModelEngine. Tworzy ją wyłącznie {@link ModelEngineHook}, i to tylko
 * gdy ModelEngine jest na serwerze - dzięki temu typy ModelEngine nigdy nie ładują się bez niego.
 * Każdy model stoi na encji-atrapie ({@link Dummy}, bez prawdziwej encji w świecie)
 * i jest rozpoznawany po kluczu nadanym przez wywołującego (np. klucz lokalizacji skrzynki).
 */
class ModelEngineBridge {

    /** Klik w hitbox potrafi przyjść jako INTERACT i INTERACT_ON naraz - drugi w tym oknie jest pomijany. */
    private static final long CLICK_DEBOUNCE_MILLIS = 200;

    private final JavaPlugin plugin;
    private final Map<String, Spawned> models = new HashMap<>();
    private final Map<UUID, String> keysByBase = new HashMap<>();
    private final Map<UUID, Long> lastClick = new HashMap<>();

    ModelEngineBridge(JavaPlugin plugin) {
        this.plugin = plugin;
        // Wymusza załadowanie API od razu: brak klasy kończy się tu, a nie w trakcie gry
        ModelEngineAPI.getAPI();
    }

    void listen(Runnable onModelsReloaded, BiConsumer<Player, String> onClick) {
        Bukkit.getPluginManager().registerEvents(new ModelEngineListener(onModelsReloaded, onClick), plugin);
    }

    /** ID wszystkich wczytanych modeli (blueprintów), alfabetycznie. */
    List<String> modelIds() {
        return ModelEngineAPI.getAPI().getModelRegistry().getOrderedId().stream().sorted().toList();
    }

    /** Nazwy animacji modelu (blueprintu), alfabetycznie; pusta lista, gdy modelu nie ma. */
    List<String> animationIds(String modelId) {
        if (!modelExists(modelId)) {
            return List.of();
        }
        return ModelEngineAPI.getBlueprint(modelId).getAnimations().keySet().stream().sorted().toList();
    }

    boolean modelExists(String modelId) {
        return modelId != null && ModelEngineAPI.getBlueprint(modelId) != null;
    }

    /**
     * Stawia model w danym miejscu i zaczyna animację bezczynności; poprzedni model o tym kluczu
     * jest usuwany. Zwraca false, gdy ModelEngine nie działa lub modelu nie ma.
     */
    /** Stawia model i zaczyna animację bezczynności; poprzedni model o tym kluczu jest usuwany. */
    boolean spawn(String key, Location location, String modelId, float yaw, ModelEngineSettings settings) {
        remove(key);
        if (!modelExists(modelId) || location.getWorld() == null) {
            return false;
        }
        Dummy<?> dummy = new Dummy<>();
        Location spot = location.clone();
        spot.setYaw(yaw);
        spot.setPitch(0);
        dummy.setLocation(spot);
        dummy.setYBodyRot(yaw);
        dummy.setYHeadRot(yaw);
        dummy.setRenderRadius(settings.renderRadius());
        dummy.setDetectingPlayers(true);

        ModeledEntity modeled = ModelEngineAPI.createModeledEntity(dummy);
        try {
            ActiveModel model = ModelEngineAPI.createActiveModel(modelId);
            modeled.addModel(model, true);
            play(model, settings.idleAnimation(), settings, false);
            models.put(key, new Spawned(dummy, modeled, model));
            keysByBase.put(dummy.getUUID(), key);
            return true;
        } catch (RuntimeException error) {
            modeled.destroy();
            dummy.setRemoved(true);
            throw error;
        }
    }

    /** Odtwarza raz animację otwarcia modelu o danym kluczu (gdy model stoi i animacja istnieje). */
    void playOpen(String key, ModelEngineSettings settings) {
        Spawned spawned = models.get(key);
        if (spawned != null) {
            play(spawned.model(), settings.openAnimation(), settings, true);
        }
    }

    void remove(String key) {
        Spawned spawned = models.remove(key);
        if (spawned == null) {
            return;
        }
        keysByBase.remove(spawned.base().getUUID());
        spawned.modeled().destroy();
        spawned.base().setRemoved(true);
    }

    void removeAll() {
        for (String key : Map.copyOf(models).keySet()) {
            remove(key);
        }
        lastClick.clear();
    }

    private static void play(ActiveModel model, String animation, ModelEngineSettings settings, boolean force) {
        if (animation == null || animation.isEmpty()) {
            return;
        }
        if (model.getBlueprint().getAnimations().containsKey(animation)) {
            model.getAnimationHandler().playAnimation(animation, settings.lerpIn(), settings.lerpOut(),
                    settings.animationSpeed(), force);
        }
    }

    private boolean debounced(Player player) {
        long now = System.currentTimeMillis();
        Long previous = lastClick.put(player.getUniqueId(), now);
        return previous != null && now - previous < CLICK_DEBOUNCE_MILLIS;
    }

    private record Spawned(Dummy<?> base, ModeledEntity modeled, ActiveModel model) {
    }

    /** Osobna klasa, żeby typy zdarzeń ModelEngine ładowały się dopiero, gdy ModelEngine jest na serwerze. */
    private final class ModelEngineListener implements Listener {

        private final Runnable onModelsReloaded;
        private final BiConsumer<Player, String> onClick;

        private ModelEngineListener(Runnable onModelsReloaded, BiConsumer<Player, String> onClick) {
            this.onModelsReloaded = onModelsReloaded;
            this.onClick = onClick;
        }

        @EventHandler
        public void onRegistration(ModelRegistrationEvent event) {
            if (event.getPhase() == ModelGenerator.Phase.FINISHED) {
                Bukkit.getScheduler().runTask(plugin, onModelsReloaded);
            }
        }

        @EventHandler
        public void onInteract(BaseEntityInteractEvent event) {
            if (event.getAction() == BaseEntityInteractEvent.Action.ATTACK || event.getSlot() != EquipmentSlot.HAND) {
                return;
            }
            BaseEntity<?> base = event.getBaseEntity();
            Player player = event.getPlayer();
            Bukkit.getScheduler().runTask(plugin, () -> {
                String key = keysByBase.get(base.getUUID());
                if (key != null && player.isOnline() && !debounced(player)) {
                    onClick.accept(player, key);
                }
            });
        }
    }
}
