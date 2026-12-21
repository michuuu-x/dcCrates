package pl.dcplugins.crates.service;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.service.RewardService;
import pl.dcplugins.crates.util.ItemBuilder;

import java.util.List;
import java.util.function.Consumer;

/**
 * Animacja "kręcenia" nagrodami w slotach GUI (styl roulette), kończąca się
 * wylosowaną nagrodą w slocie finałowym. Nagrody prezentowane są wraz z ich
 * rzadkością (lore + efekt świecenia), jeśli mają przypisaną.
 */
public class CrateOpenAnimation extends BukkitRunnable {

    private final JavaPlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final List<Integer> rouletteSlots;
    private final int finalSlot;
    private final Crate crate;
    private final RewardService rewardService;
    private final RewardPresentationService presentationService;
    private final int durationTicks;
    private final int intervalTicks;
    private final Sound tickSound;
    private final Sound finishSound;
    private final float tickVolume;
    private final float tickPitch;
    private final float finishVolume;
    private final float finishPitch;
    private final Consumer<CrateReward> onFinish;

    private int elapsed = 0;
    private final CrateReward finalReward;

    public CrateOpenAnimation(JavaPlugin plugin, Player player, Inventory inventory, List<Integer> rouletteSlots,
                               int finalSlot, Crate crate, RewardService rewardService,
                               RewardPresentationService presentationService, CrateReward finalReward,
                               int durationTicks, int intervalTicks, Sound tickSound, Sound finishSound,
                               float tickVolume, float tickPitch, float finishVolume, float finishPitch,
                               Consumer<CrateReward> onFinish) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = inventory;
        this.rouletteSlots = rouletteSlots;
        this.finalSlot = finalSlot;
        this.crate = crate;
        this.rewardService = rewardService;
        this.presentationService = presentationService;
        this.finalReward = finalReward;
        this.durationTicks = durationTicks;
        this.intervalTicks = intervalTicks;
        this.tickSound = tickSound;
        this.finishSound = finishSound;
        this.tickVolume = tickVolume;
        this.tickPitch = tickPitch;
        this.finishVolume = finishVolume;
        this.finishPitch = finishPitch;
        this.onFinish = onFinish;
    }

    public void start() {
        runTaskTimer(plugin, 0L, intervalTicks);
    }

    @Override
    public void run() {
        if (elapsed >= durationTicks) {
            cancel();
            if (finalReward != null) {
                // Finałowa nagroda zawsze świeci (efekt "wygranej"), niezależnie od tego,
                // czy ma przypisaną rzadkość - to buildDetailed dokłada dodatkowo, jeśli tak.
                ItemStack finalDisplay = new ItemBuilder(presentationService.buildDetailed(crate, finalReward)).glow(true).build();
                inventory.setItem(finalSlot, finalDisplay);
            }
            player.playSound(player.getLocation(), finishSound, finishVolume, finishPitch);
            onFinish.accept(finalReward);
            return;
        }

        for (int slot : rouletteSlots) {
            CrateReward random = rewardService.randomForAnimation(crate.getRewards());
            if (random == null) continue;
            inventory.setItem(slot, presentationService.buildSimple(random));
        }
        player.playSound(player.getLocation(), tickSound, tickVolume, tickPitch);
        elapsed += intervalTicks;
    }
}
