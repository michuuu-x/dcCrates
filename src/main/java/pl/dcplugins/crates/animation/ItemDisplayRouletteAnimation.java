package pl.dcplugins.crates.animation;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.service.RewardService;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Fizyczna animacja "ruletki" nad blokiem skrzynki - rząd encji ItemDisplay, które
 * cyklicznie zmieniają prezentowany item, stopniowo zwalniając (rosnący odstęp między
 * przełączeniami), aż zatrzymają się na wylosowanej nagrodzie w środkowym slocie.
 * Finałowa nagroda dodatkowo płynnie powiększa się (scale), z towarzyszącymi
 * cząsteczkami i dźwiękiem. Nagrody z przypisaną rzadkością świecą się (enchant glow).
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

    private final List<ItemDisplay> displays = new ArrayList<>();
    private final CrateReward finalReward;
    private int centerIndex;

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
        double heightOffset = configManager.getWorldAnimationHeightOffset();
        double forwardOffset = configManager.getWorldAnimationForwardOffset();
        double sideOffset = configManager.getWorldAnimationSideOffset();
        this.centerIndex = count / 2;
        // Odstęp między encjami wyliczany tak, aby skrajne encje nie wykraczały poza maxWidth
        // (odległość od środka do skrajnego przedmiotu) - niezależnie od item-count.
        double spacing = centerIndex > 0 ? maxWidth / centerIndex : 0;

        // Wektor "w bok" i "do przodu" względem gracza, żeby rząd itemów ułożył się
        // poziomo przed nim, z możliwością dodatkowego przesunięcia z configu.
        Vector look = player.getLocation().getDirection().setY(0).normalize();
        Vector side = new Vector(-look.getZ(), 0, look.getX()).normalize();

        // Block.getLocation() zwraca narożnik bloku (x.0, z.0), więc dodajemy 0.5 do X i Z,
        // żeby animacja była wyśrodkowana dokładnie nad środkiem bloku.
        Location center = baseLocation.clone().add(0.5, heightOffset, 0.5)
                .add(look.clone().multiply(forwardOffset))
                .add(side.clone().multiply(sideOffset));
        double scaleNormal = configManager.getWorldAnimationScaleNormal();

        for (int i = 0; i < count; i++) {
            double offset = (i - centerIndex) * spacing;
            Location loc = center.clone().add(side.clone().multiply(offset));
            ItemDisplay display = loc.getWorld().spawn(loc, ItemDisplay.class, d -> {
                d.setBillboard(Display.Billboard.CENTER);
                d.setItemStack(randomItem());
                d.setTransformation(scaledTransformation(scaleNormal));
                d.setPersistent(false);
            });
            displays.add(display);
        }

        runSteps(0, configManager.getWorldAnimationSteps());
    }

    private void runSteps(int step, int totalSteps) {
        if (step >= totalSteps) {
            finish();
            return;
        }
        for (int i = 0; i < displays.size(); i++) {
            ItemDisplay display = displays.get(i);
            if (display == null || display.isDead()) continue;
            if (step == totalSteps - 1 && i == centerIndex) {
                // Ostatni krok - środkowy slot od razu pokazuje finałową nagrodę.
                display.setItemStack(finalReward == null ? null : presentationService.buildSimple(finalReward));
            } else {
                display.setItemStack(randomItem());
            }
        }
        int delay = nextDelay(step, totalSteps);
        Bukkit.getScheduler().runTaskLater(plugin, () -> runSteps(step + 1, totalSteps), delay);
    }

    /**
     * Odstęp między kolejnymi przełączeniami rośnie kwadratowo wraz z postępem animacji,
     * dając efekt naturalnego "zwalniania" ruletki pod koniec.
     */
    private int nextDelay(int step, int totalSteps) {
        int start = configManager.getWorldAnimationStartIntervalTicks();
        int max = configManager.getWorldAnimationMaxIntervalTicks();
        double progress = totalSteps <= 1 ? 1 : (double) step / (double) (totalSteps - 1);
        double eased = progress * progress;
        return Math.max(1, (int) Math.round(start + (max - start) * eased));
    }

    private void finish() {
        ItemDisplay center = displays.isEmpty() ? null : displays.get(centerIndex);
        if (center != null && !center.isDead() && finalReward != null) {
            double scaleFinal = configManager.getWorldAnimationScaleFinal();
            int interpolation = configManager.getWorldAnimationScaleInterpolationTicks();
            center.setInterpolationDuration(interpolation);
            center.setInterpolationDelay(0);
            center.setTransformation(scaledTransformation(scaleFinal));

            Location loc = center.getLocation();
            spawnFinishParticles(loc);
            float volume = (float) configManager.getWorldAnimationSoundFinishVolume();
            float pitch = (float) configManager.getWorldAnimationSoundFinishPitch();
            player.playSound(loc, safeSound(configManager.getSoundFinish()), volume, pitch);
        }

        int despawnDelay = configManager.getWorldAnimationDespawnDelayTicks();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (ItemDisplay display : displays) {
                if (display != null && !display.isDead()) {
                    display.remove();
                }
            }
            onFinish.accept(finalReward);
        }, despawnDelay);
    }

    private void spawnFinishParticles(Location loc) {
        String particleName = configManager.getWorldAnimationParticle();
        int particleCount = configManager.getWorldAnimationParticleCount();
        double offsetX = configManager.getWorldAnimationParticleOffsetX();
        double offsetY = configManager.getWorldAnimationParticleOffsetY();
        double offsetZ = configManager.getWorldAnimationParticleOffsetZ();
        double speed = configManager.getWorldAnimationParticleSpeed();
        try {
            Particle particle = Particle.valueOf(particleName);
            loc.getWorld().spawnParticle(particle, loc, particleCount, offsetX, offsetY, offsetZ, speed);
        } catch (IllegalArgumentException ignored) {
            // Nieprawidłowa nazwa cząsteczki w configu - pomijamy efekt cząsteczek.
        }
    }

    private ItemStack randomItem() {
        CrateReward random = rewardService.randomForAnimation(rewardPool);
        return random == null ? null : presentationService.buildSimple(random);
    }

    private Transformation scaledTransformation(double scale) {
        float s = (float) scale;
        return new Transformation(
                new Vector3f(0, 0, 0),
                new Quaternionf(),
                new Vector3f(s, s, s),
                new Quaternionf()
        );
    }

    private Sound safeSound(String raw) {
        return pl.dcplugins.crates.util.SoundUtil.resolve(raw, Sound.ENTITY_PLAYER_LEVELUP);
    }
}
