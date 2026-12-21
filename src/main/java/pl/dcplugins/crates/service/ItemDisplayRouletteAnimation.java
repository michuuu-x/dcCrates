package pl.dcplugins.crates.service;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Display;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.block.BlockFace;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.HologramSettings;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.util.TextUtil;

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
    private final MessagesManager messages;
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
    /** Nazwy nad przedmiotami taśmy (animation.world.names): numer przedmiotu -> TextDisplay. */
    private final Map<Integer, TextDisplay> names = new HashMap<>();
    /** Nagroda na danym miejscu taśmy (do nazwy nad przedmiotem). */
    private final Map<Integer, CrateReward> stripRewards = new HashMap<>();
    private HologramSettings nameSettings;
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

    public ItemDisplayRouletteAnimation(JavaPlugin plugin, ConfigManager configManager, MessagesManager messages,
                                         Location baseLocation, Player player, List<CrateReward> rewardPool,
                                         RewardService rewardService, RewardPresentationService presentationService,
                                         CrateReward finalReward, Consumer<CrateReward> onFinish) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.messages = messages;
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
        this.nameSettings = configManager.getWorldNameSettings();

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
                CrateReward reward = rewardAt(index);
                stripRewards.put(index, reward);
                display = loc.getWorld().spawn(loc, ItemDisplay.class, d -> {
                    d.setBillboard(Display.Billboard.CENTER);
                    d.setItemStack(reward == null ? null : presentationService.buildSimple(reward));
                    d.setTransformation(scaled(0));
                    d.setTeleportDuration(smoothTicks);
                    d.setPersistent(false);
                });
                displays.put(index, display);
                sentScales.put(index, 0f);
            } else {
                display.teleport(loc);
            }
            Float previous = sentScales.get(index);
            updateScale(index, display, scale);
            updateName(index, loc, scale, previous == null || previous != scale);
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

    /**
     * Nazwa nagrody nad przedmiotem (animation.world.names): podąża za przedmiotem, a przy krawędziach
     * maleje i rośnie razem z nim. Skalę wysyła tylko przy zmianie.
     */
    private void updateName(int index, Location itemLocation, float itemScale, boolean scaleChanged) {
        if (!nameSettings.enabled()) return;
        CrateReward reward = stripRewards.get(index);
        if (reward == null) return;
        float factor = scaleNormal > 0 ? (float) (itemScale / scaleNormal) : 1f;
        Location loc = nameLocation(itemLocation, factor);
        TextDisplay name = names.get(index);
        if (name == null || !name.isValid()) {
            if (itemScale <= 0) return;
            name = loc.getWorld().spawn(loc, TextDisplay.class, d -> {
                applyNameSettings(d);
                d.text(TextUtil.parse(messages.raw("animation.world-name").replace("<reward>", reward.getDisplayName())));
                d.setTransformation(scaled(0));
                d.setTeleportDuration(smoothTicks);
                d.setPersistent(false);
            });
            names.put(index, name);
            scaleChanged = true;
        } else {
            name.teleport(loc);
        }
        if (scaleChanged) {
            name.setInterpolationDelay(0);
            name.setInterpolationDuration(smoothTicks);
            name.setTransformation(scaled(nameSettings.scale() * factor));
        }
    }

    /** Miejsce nazwy: nad przedmiotem o offset z configu (przesunięcie rośnie ze skalą przedmiotu). */
    private Location nameLocation(Location itemLocation, float factor) {
        Location loc = itemLocation.clone().add(nameSettings.offset().clone().multiply(factor));
        BlockFace facing = nameSettings.facing();
        loc.setDirection(new Vector(facing.getModX(), 0, facing.getModZ()));
        return loc;
    }

    private void applyNameSettings(TextDisplay display) {
        display.setBillboard(nameSettings.billboard());
        display.setAlignment(nameSettings.alignment());
        display.setShadowed(nameSettings.shadow());
        display.setSeeThrough(nameSettings.seeThrough());
        display.setViewRange(nameSettings.viewRange());
        if (nameSettings.background() == null) {
            display.setDefaultBackground(true);
        } else {
            display.setDefaultBackground(false);
            display.setBackgroundColor(nameSettings.background());
        }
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
                stripRewards.remove(entry.getKey());
                TextDisplay name = names.remove(entry.getKey());
                if (name != null && name.isValid()) name.remove();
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

    /** Nagroda taśmy: w miejscu, które zatrzyma się na środku - wylosowana, gdzie indziej losowa. */
    private CrateReward rewardAt(int index) {
        if (index == steps + centerIndex && finalReward != null) {
            return finalReward;
        }
        return rewardService.randomForAnimation(rewardPool);
    }

    private void finish() {
        ItemDisplay winner = displays.get(steps + centerIndex);
        if (winner != null && winner.isValid() && finalReward != null) {
            winner.setInterpolationDelay(0);
            winner.setInterpolationDuration(configManager.getWorldAnimationScaleInterpolationTicks());
            winner.setTransformation(scaled((float) configManager.getWorldAnimationScaleFinal()));
            enlargeWinnerName(winner.getLocation());
            applyWinnerGlow(winner);

            Location loc = winner.getLocation();
            if (configManager.isWorldAnimationParticlesEnabled()) {
                spawnFinishParticles(loc);
            }
            player.playSound(loc, safeSound(configManager.getSoundFinish(), Sound.ENTITY_PLAYER_LEVELUP),
                    (float) configManager.getWorldAnimationSoundFinishVolume(),
                    (float) configManager.getWorldAnimationSoundFinishPitch());
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (ItemDisplay display : displays.values()) {
                if (display.isValid()) display.remove();
            }
            displays.clear();
            for (TextDisplay name : names.values()) {
                if (name.isValid()) name.remove();
            }
            names.clear();
            onFinish.accept(finalReward);
        }, configManager.getWorldAnimationDespawnDelayTicks());
    }

    /** Nazwa wygranej rośnie i unosi się razem z powiększoną nagrodą. */
    private void enlargeWinnerName(Location winnerLocation) {
        TextDisplay name = names.get(steps + centerIndex);
        if (name == null || !name.isValid() || scaleNormal <= 0) return;
        float factor = (float) (configManager.getWorldAnimationScaleFinal() / scaleNormal);
        name.setTeleportDuration(Math.min(59, configManager.getWorldAnimationScaleInterpolationTicks()));
        name.teleport(nameLocation(winnerLocation, factor));
        name.setInterpolationDelay(0);
        name.setInterpolationDuration(configManager.getWorldAnimationScaleInterpolationTicks());
        name.setTransformation(scaled(nameSettings.scale() * factor));
    }

    /** Poświata (glow) wokół wylosowanej nagrody - opcjonalna, z kolorem z configu. */
    private void applyWinnerGlow(ItemDisplay winner) {
        if (!configManager.isWorldAnimationGlowEnabled()) return;
        winner.setGlowColorOverride(parseColor(configManager.getWorldAnimationGlowColor()));
        winner.setGlowing(true);
    }

    /** Kolor "#RRGGBB"; pusty lub nieprawidłowy = domyślny kolor poświaty (null). */
    private static Color parseColor(String raw) {
        if (raw == null || raw.isBlank()) return null;
        try {
            return Color.fromRGB(Integer.parseInt(raw.trim().replace("#", ""), 16) & 0xFFFFFF);
        } catch (NumberFormatException e) {
            return null;
        }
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
