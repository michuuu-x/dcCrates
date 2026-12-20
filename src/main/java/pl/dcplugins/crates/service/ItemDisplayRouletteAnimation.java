package pl.dcplugins.crates.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.model.CrateReward;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Fizyczna animacja "ruletki" nad blokiem skrzynki: taśma encji ItemDisplay płynnie przesuwa się w bok
 * i łagodnie zwalnia (ease-out), aż w środkowym miejscu zatrzyma się wylosowana nagroda.
 * <p>
 * Taśma to ciąg przedmiotów o numerach 0..N; {@code position} mówi, o ile miejsc taśma już się przesunęła
 * (od 0 do {@code steps}). Encje istnieją tylko dla przedmiotów w zasięgu ruletki: co klatkę przesuwają się
 * wygładzonym teleportem, a przy krawędziach płynnie maleją i rosną (wjazd i zjazd). Przejście każdego
 * przedmiotu przez środek gra dźwięk kliknięcia. Na końcu nagroda powiększa się z cząsteczkami i dźwiękiem.
 */
public class ItemDisplayRouletteAnimation {

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final Location baseLocation;
    private final Player player;
    private final List<CrateReward> rewardPool;
    private final RewardService rewardService;
    private final RewardPresentationService presentationService;
    private final Consumer<CrateReward> onFinish;
    private final CrateReward finalReward;

    /** Encje widocznych przedmiotów taśmy: numer przedmiotu -> encja. */
    private final Map<Integer, ItemDisplay> displays = new HashMap<>();
    /** Ostatnio wysłana skala encji: numer przedmiotu -> skala (transformację wysyłamy tylko przy zmianie). */
    private final Map<Integer, Float> sentScales = new HashMap<>();
    private Location center;
    private Vector side;
    private double spacing;
    private int centerIndex;
    private int steps;
    private int durationTicks;
    private int frameTicks;
    /** Czas wygładzania ruchu i skali po stronie klienta: frame-ticks + zapas, żeby spóźniony pakiet nie zatrzymywał przedmiotu. */
    private int smoothTicks;
    private double scaleNormal;
    private int elapsed;
    private int lastClick;
    private BukkitTask task;

    public ItemDisplayRouletteAnimation(JavaPlugin plugin, ConfigManager configManager, Location baseLocation,
                                         Player player, List<CrateReward> rewardPool, RewardService rewardService,
                                         RewardPresentationService presentationService, CrateReward finalReward,
                                         Consumer<CrateReward> onFinish) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.baseLocation = baseLocation;
        this.player = player;
        this.rewardPool = rewardPool;
        this.rewardService = rewardService;
        this.presentationService = presentationService;
        this.finalReward = finalReward;
        this.onFinish = onFinish;
    }

    public void start() {
        if (rewardPool == null || rewardPool.isEmpty()) {
            onFinish.accept(null);
            return;
        }

        int count = Math.max(1, configManager.getWorldAnimationItemCount());
        double maxWidth = configManager.getWorldAnimationMaxWidth();
        this.centerIndex = count / 2;
        // Odstęp tak, żeby skrajne przedmioty nie wychodziły poza max-width od środka
        this.spacing = centerIndex > 0 ? maxWidth / centerIndex : maxWidth;
        this.steps = Math.max(1, configManager.getWorldAnimationSteps());
        this.durationTicks = Math.max(1, configManager.getWorldAnimationDurationTicks());
        this.frameTicks = Math.max(1, configManager.getWorldAnimationFrameTicks());
        // Klient przyjmuje czas interpolacji teleportu do 59 ticków
        this.smoothTicks = Math.min(59, frameTicks + Math.max(0, configManager.getWorldAnimationSmoothingTicks()));
        this.scaleNormal = configManager.getWorldAnimationScaleNormal();

        // Rząd poziomo przed graczem: "w bok" i "do przodu" względem jego spojrzenia
        Vector look = player.getLocation().getDirection().setY(0);
        if (look.lengthSquared() < 1.0E-6) look = new Vector(0, 0, 1);
        look.normalize();
        this.side = new Vector(-look.getZ(), 0, look.getX()).normalize();

        // Block.getLocation() to narożnik bloku, więc +0.5 w X i Z - środek bloku
        this.center = baseLocation.clone().add(0.5, configManager.getWorldAnimationHeightOffset(), 0.5)
                .add(look.clone().multiply(configManager.getWorldAnimationForwardOffset()))
                .add(side.clone().multiply(configManager.getWorldAnimationSideOffset()));

        frame();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, frameTicks, frameTicks);
    }

    private void tick() {
        elapsed += frameTicks;
        frame();
        if (elapsed >= durationTicks) {
            task.cancel();
            finish();
        }
    }

    /** Położenie taśmy (0..steps) z łagodnym zwalnianiem: szybko na początku, wolno na końcu. */
    private double position() {
        double t = Math.min(1.0, (double) elapsed / durationTicks);
        double remaining = 1 - t;
        return steps * (1 - remaining * remaining * remaining);
    }

    /** Jedna klatka: przedmioty w zasięgu przesuwają się na nowe miejsca, te poza nim znikają. */
    private void frame() {
        double position = position();
        int first = (int) Math.floor(position);
        int last = first + 2 * centerIndex + 2;
        for (int index = first; index <= last; index++) {
            double offset = index - position - centerIndex; // w miejscach od środka, ujemne = w lewo
            float scale = edgeScale(offset);
            Location loc = center.clone().add(side.clone().multiply(offset * spacing));
            ItemDisplay display = displays.get(index);
            if (display == null || !display.isValid()) {
                if (scale <= 0) continue;
                int stripIndex = index;
                display = loc.getWorld().spawn(loc, ItemDisplay.class, d -> {
                    d.setBillboard(Display.Billboard.CENTER);
                    d.setItemStack(itemAt(stripIndex));
                    d.setTransformation(scaled(0));
                    d.setTeleportDuration(smoothTicks);
                    d.setPersistent(false);
                });
                displays.put(index, display);
                sentScales.put(index, 0f);
            } else {
                display.teleport(loc);
            }
            updateScale(index, display, scale);
        }
        removeOutside(first, last);
        playClick(position);
    }

    /**
     * Wysyła nową skalę tylko, gdy się zmieniła (przy krawędziach). Ponowne wysłanie tej samej transformacji
     * restartowałoby interpolację u klienta i dokładało zbędne pakiety co tick.
     */
    private void updateScale(int index, ItemDisplay display, float scale) {
        Float sent = sentScales.get(index);
        if (sent != null && sent == scale) return;
        sentScales.put(index, scale);
        display.setInterpolationDelay(0);
        display.setInterpolationDuration(smoothTicks);
        display.setTransformation(scaled(scale));
    }

    /** Pełna skala w zasięgu ruletki, płynne zmniejszanie do zera w ostatnim miejscu za krawędzią. */
    private float edgeScale(double offset) {
        double fade = Math.clamp(centerIndex + 1 - Math.abs(offset), 0.0, 1.0);
        return (float) (scaleNormal * fade);
    }

    private void removeOutside(int first, int last) {
        Iterator<Map.Entry<Integer, ItemDisplay>> it = displays.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ItemDisplay> entry = it.next();
            if (entry.getKey() < first || entry.getKey() > last) {
                if (entry.getValue().isValid()) entry.getValue().remove();
                sentScales.remove(entry.getKey());
                it.remove();
            }
        }
    }

    /** Klik przy każdym przedmiocie, który minął środek (z zwalnianiem kliki same rzedną). */
    private void playClick(double position) {
        int passed = (int) Math.floor(position);
        if (passed == lastClick) return;
        lastClick = passed;
        player.playSound(center, safeSound(configManager.getSoundTick(), Sound.UI_BUTTON_CLICK),
                (float) configManager.getSoundTickVolume(), (float) configManager.getSoundTickPitch());
    }

    /** Przedmiot taśmy: w miejscu, które zatrzyma się na środku - wylosowana nagroda, gdzie indziej losowy. */
    private ItemStack itemAt(int index) {
        if (index == steps + centerIndex && finalReward != null) {
            return presentationService.buildSimple(finalReward);
        }
        CrateReward random = rewardService.randomForAnimation(rewardPool);
        return random == null ? null : presentationService.buildSimple(random);
    }

    private void finish() {
        ItemDisplay winner = displays.get(steps + centerIndex);
        if (winner != null && winner.isValid() && finalReward != null) {
            winner.setInterpolationDelay(0);
            winner.setInterpolationDuration(configManager.getWorldAnimationScaleInterpolationTicks());
            winner.setTransformation(scaled((float) configManager.getWorldAnimationScaleFinal()));

            Location loc = winner.getLocation();
            spawnFinishParticles(loc);
            player.playSound(loc, safeSound(configManager.getSoundFinish(), Sound.ENTITY_PLAYER_LEVELUP),
                    (float) configManager.getWorldAnimationSoundFinishVolume(),
                    (float) configManager.getWorldAnimationSoundFinishPitch());
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (ItemDisplay display : displays.values()) {
                if (display.isValid()) display.remove();
            }
            displays.clear();
            onFinish.accept(finalReward);
        }, configManager.getWorldAnimationDespawnDelayTicks());
    }

    private void spawnFinishParticles(Location loc) {
        try {
            Particle particle = Particle.valueOf(configManager.getWorldAnimationParticle());
            loc.getWorld().spawnParticle(particle, loc, configManager.getWorldAnimationParticleCount(),
                    configManager.getWorldAnimationParticleOffsetX(), configManager.getWorldAnimationParticleOffsetY(),
                    configManager.getWorldAnimationParticleOffsetZ(), configManager.getWorldAnimationParticleSpeed());
        } catch (IllegalArgumentException ignored) {
            // Nieprawidłowa nazwa cząsteczki w configu - pomijamy efekt cząsteczek.
        }
    }

    private static Transformation scaled(float scale) {
        return new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf());
    }

    private static Sound safeSound(String raw, Sound fallback) {
        return pl.dcplugins.crates.util.SoundUtil.resolve(raw, fallback);
    }
}
