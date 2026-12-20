package pl.dcplugins.crates.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.EffectsSettings;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateLocation;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.ParticleShape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Efekty skrzyń (włączane per skrzynka w menu efektów): cząsteczki w wybranym kształcie wokół bloku
 * i nagrody (encje ItemDisplay) krążące nad blokiem, które co jakiś czas płynnie zmieniają się na inne.
 * Jedno zadanie co tick obsługuje wszystkie bloki; efekty działają tylko przy graczu w pobliżu.
 * Encje są nietrwałe (nie zapisują się w świecie) i odtwarzają się same, gdy chunk znów się załaduje.
 */
public class CrateEffectsManager {

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final CrateService crateService;
    private final RewardPresentationService presentationService;
    private final CrateOpenService crateOpenService;

    private final Map<String, RewardOrbit> orbits = new HashMap<>();
    private EffectsSettings settings;
    private BukkitTask task;
    private long tick;

    public CrateEffectsManager(JavaPlugin plugin, ConfigManager configManager, CrateService crateService,
                               RewardPresentationService presentationService, CrateOpenService crateOpenService) {
        this.plugin = plugin;
        this.crateOpenService = crateOpenService;
        this.configManager = configManager;
        this.crateService = crateService;
        this.presentationService = presentationService;
    }

    public EffectsSettings settings() {
        return settings != null ? settings : configManager.getEffectsSettings();
    }

    /** Start (i restart po przeładowaniu configu): nowe ustawienia, encje tworzą się od nowa. */
    public void start() {
        stop();
        settings = configManager.getEffectsSettings();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        orbits.values().forEach(RewardOrbit::remove);
        orbits.clear();
    }

    /** Po zmianie efektów w edytorze: krążące nagrody tej skrzynki tworzą się od nowa przy następnym ticku. */
    public void refreshCrate(String crateId) {
        Iterator<Map.Entry<String, RewardOrbit>> it = orbits.entrySet().iterator();
        while (it.hasNext()) {
            RewardOrbit orbit = it.next().getValue();
            if (orbit.crateId.equals(crateId)) {
                orbit.remove();
                it.remove();
            }
        }
    }

    private void tick() {
        tick++;
        Set<String> active = new HashSet<>();
        for (CrateLocation location : crateService.getAllLocations()) {
            Crate crate = crateService.get(location.getCrateId());
            if (crate == null || (!crate.isParticlesEnabled() && !crate.isRewardsDisplayEnabled())) continue;
            // Już środek bloku w poziomie (x + 0.5, z + 0.5) - bez ponownego dodawania 0.5
            Location base = crateService.toBukkitLocation(location);
            if (base == null || base.getWorld() == null
                    || !base.getWorld().isChunkLoaded(base.getBlockX() >> 4, base.getBlockZ() >> 4)) continue;
            if (!playerNearby(base)) continue;

            if (crate.isParticlesEnabled() && tick % settings.particleIntervalTicks() == 0) {
                drawParticles(crate, base);
            }
            // Na czas animacji WORLD nad tym blokiem krążące nagrody znikają, żeby nie nachodziły na ruletkę
            if (crate.isRewardsDisplayEnabled() && !crate.getRewards().isEmpty()
                    && !crateOpenService.isWorldAnimationRunning(base)) {
                active.add(location.key());
                orbits.computeIfAbsent(location.key(), key -> new RewardOrbit(crate.getId())).update(crate, base);
            }
        }
        // Nagrody bloków bez efektu, bez graczy w pobliżu albo w niezaładowanych chunkach znikają
        Iterator<Map.Entry<String, RewardOrbit>> it = orbits.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<String, RewardOrbit> entry = it.next();
            if (!active.contains(entry.getKey())) {
                entry.getValue().remove();
                it.remove();
            }
        }
    }

    private boolean playerNearby(Location base) {
        double max = settings.playerDistance() * settings.playerDistance();
        for (Player player : base.getWorld().getPlayers()) {
            if (player.getLocation().distanceSquared(base) <= max) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ cząsteczki

    /** Cząsteczka skrzynki: jej własna (jeśli poprawna) albo default-particle z config.yml. */
    public Particle particleFor(Crate crate) {
        Particle own = EffectsSettings.parseParticle(crate.getParticle());
        return own != null ? own : settings().defaultParticle();
    }

    public ParticleShape shapeFor(Crate crate) {
        return crate.getParticleShape() != null ? crate.getParticleShape() : settings().defaultShape();
    }

    private void drawParticles(Crate crate, Location base) {
        ParticleShape shape = shapeFor(crate);
        Particle particle = particleFor(crate);
        int step = (int) ((tick / settings.particleIntervalTicks()) % shape.frames());
        World world = base.getWorld();
        for (Vector point : ParticleShapeRenderer.points(shape, step, settings.particleSize())) {
            world.spawnParticle(particle, base.clone().add(point), 1, 0, 0, 0, settings.particleSpeed());
        }
    }

    // ------------------------------------------------------------------ krążące nagrody

    /** Liczba krążących nagród skrzynki: własna albo default-count, najwyżej max-count. */
    public int rewardsCountFor(Crate crate) {
        int count = crate.getRewardsDisplayCount() > 0 ? crate.getRewardsDisplayCount() : settings().rewardsDefaultCount();
        return Math.min(count, settings().rewardsMaxCount());
    }

    /** Nagrody krążące nad jednym blokiem skrzynki. */
    private final class RewardOrbit {

        private final String crateId;
        private final List<ItemDisplay> displays = new ArrayList<>();
        private final List<CrateReward> shown = new ArrayList<>();
        private double angle;
        private long nextSwap;

        private RewardOrbit(String crateId) {
            this.crateId = crateId;
        }

        void update(Crate crate, Location base) {
            int count = Math.min(rewardsCountFor(crate), crate.getRewards().size());
            if (displays.size() != count || displays.stream().anyMatch(d -> !d.isValid())) {
                spawn(crate, base, count);
            }
            if (tick % settings.rewardsUpdateTicks() == 0) {
                move(base);
            }
            if (tick >= nextSwap) {
                swap(crate);
                nextSwap = tick + settings.swapSeconds() * 20L;
            }
        }

        private void spawn(Crate crate, Location base, int count) {
            remove();
            List<CrateReward> pool = new ArrayList<>(crate.getRewards());
            Collections.shuffle(pool);
            for (int i = 0; i < count; i++) {
                CrateReward reward = pool.get(i);
                Location loc = position(base, i, count);
                ItemDisplay display = base.getWorld().spawn(loc, ItemDisplay.class, d -> {
                    d.setItemStack(presentationService.buildSimple(reward));
                    d.setTransformation(scale(settings.rewardsScale()));
                    d.setBillboard(Display.Billboard.FIXED);
                    d.setViewRange(settings.rewardsViewRange());
                    d.setTeleportDuration(settings.rewardsUpdateTicks());
                    d.setPersistent(false);
                });
                displays.add(display);
                shown.add(reward);
            }
            nextSwap = tick + settings.swapSeconds() * 20L;
        }

        private void move(Location base) {
            angle = (angle + settings.orbitSpeed() * settings.rewardsUpdateTicks()) % 360;
            for (int i = 0; i < displays.size(); i++) {
                displays.get(i).teleport(position(base, i, displays.size()));
            }
        }

        /** Miejsce i-tej nagrody na okręgu; przedmiot obraca się razem z okręgiem i lekko unosi. */
        private Location position(Location base, int index, int count) {
            double degrees = angle + 360.0 * index / count;
            double radians = Math.toRadians(degrees);
            double bob = Math.sin(tick / 10.0 + index) * settings.bobHeight();
            Location loc = base.clone().add(
                    Math.cos(radians) * settings.rewardsRadius(),
                    settings.rewardsHeight() + bob,
                    Math.sin(radians) * settings.rewardsRadius());
            loc.setYaw((float) degrees);
            loc.setPitch(0);
            return loc;
        }

        /** Płynna zmiana: przedmioty po kolei maleją do zera, zmieniają się na inną nagrodę i rosną. */
        private void swap(Crate crate) {
            List<CrateReward> rewards = crate.getRewards();
            if (rewards.size() <= displays.size()) return; // nie ma innych nagród do pokazania
            List<CrateReward> pool = new ArrayList<>(rewards);
            pool.removeAll(shown);
            Collections.shuffle(pool);
            for (int i = 0; i < displays.size() && i < pool.size(); i++) {
                ItemDisplay display = displays.get(i);
                CrateReward next = pool.get(i);
                int index = i;
                long delay = (long) i * settings.swapStaggerTicks();
                Bukkit.getScheduler().runTaskLater(plugin, () -> {
                    if (!display.isValid()) return;
                    animateScale(display, 0f);
                    Bukkit.getScheduler().runTaskLater(plugin, () -> {
                        if (!display.isValid()) return;
                        display.setItemStack(presentationService.buildSimple(next));
                        if (index < shown.size()) shown.set(index, next);
                        animateScale(display, settings.rewardsScale());
                    }, settings.swapTicks());
                }, delay);
            }
        }

        private void animateScale(ItemDisplay display, float scale) {
            display.setInterpolationDelay(0);
            display.setInterpolationDuration(settings.swapTicks());
            display.setTransformation(scale(scale));
        }

        void remove() {
            for (ItemDisplay display : displays) {
                if (display.isValid()) display.remove();
            }
            displays.clear();
            shown.clear();
        }
    }

    private static Transformation scale(float scale) {
        return new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(scale, scale, scale), new AxisAngle4f());
    }
}
