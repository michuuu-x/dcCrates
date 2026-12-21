package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.service.RewardService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * GUI animacji masowego otwierania ("Otwieranie x5: <nazwa>" ze screenshota).
 * Każde z otwarć zajmuje jeden rząd (max 5), w którym leci niezależna "ruletka" -
 * wszystkie rzędy zatrzymują się jednocześnie na tej samej kolumnie (target-column),
 * a kolumna ta jest oznaczona zieloną szybą w dodatkowym rzędzie-znaczniku pod animacją.
 */
public class MassOpenAnimationGui extends AbstractCrateGui {

    /** Domyślne {@code close-delay-ticks}: 2 s na obejrzenie wygranych. */
    private static final long DEFAULT_CLOSE_DELAY = 40;

    private final Crate crate;
    private final int amount;
    private final int targetColumn;

    public MassOpenAnimationGui(JavaPlugin plugin, GuiConfig guiConfig, ConfigManager configManager,
                                 RewardService rewardService, RewardPresentationService presentationService,
                                 Crate crate, List<CrateReward> finalRewards,
                                 BiConsumer<Player, List<CrateReward>> onFinish, Player player) {
        this.crate = crate;
        this.amount = finalRewards.size();

        var section = guiConfig.raw().getConfigurationSection("mass-open-animation");
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("amount", String.valueOf(amount));
        placeholders.put("crate_name", crate.getDisplayName());

        // Rozmiar GUI dopasowany do liczby otwieranych skrzyń: jeden rząd animacji na każde
        // otwarcie + jeden rząd na znacznik kolumny docelowej, ograniczony do 6 rzędów (max
        // rozmiar inventory w Minecrafcie).
        int size = Math.min(54, Math.max(18, (amount + 1) * 9));
        create(TextUtil.parse(section.getString("title", "<white>Otwieranie x<amount>: <crate_name>"), placeholders), size);

        this.targetColumn = section.getInt("target-column", 4);
        if (section.getBoolean("lock-while-rolling", true)) lockClose(plugin);
        long closeDelayTicks = section.getLong("close-delay-ticks", DEFAULT_CLOSE_DELAY);
        Material markerMaterial = Material.matchMaterial(section.getString("marker-material", "LIME_STAINED_GLASS_PANE"));

        int markerRow = amount;
        int markerSlot = markerRow * 9 + targetColumn;
        if (markerSlot < size) {
            inventory.setItem(markerSlot, new ItemBuilder(markerMaterial).name(" ").build());
        }

        int durationTicks = crate.getAnimationDurationTicks() > 0 ? crate.getAnimationDurationTicks() : configManager.getAnimationDurationTicks();
        int intervalTicks = configManager.getAnimationIntervalTicks();
        Sound tickSound = safeSound(configManager.getSoundTick());
        Sound finishSound = safeSound(configManager.getSoundFinish());
        List<CrateReward> rewardPool = crate.getRewards();

        new BukkitRunnable() {
            int elapsed = 0;

            @Override
            public void run() {
                if (elapsed >= durationTicks) {
                    cancel();
                    for (int row = 0; row < amount; row++) {
                        CrateReward reward = finalRewards.get(row);
                        if (reward == null) continue;
                        // Finałowa nagroda zawsze świeci (efekt "wygranej"), niezależnie od
                        // tego, czy ma przypisaną rzadkość.
                        ItemStack finalDisplay = new ItemBuilder(presentationService.buildDetailed(crate, reward)).glow(true).build();
                        inventory.setItem(row * 9 + targetColumn, finalDisplay);
                        for (int col = 0; col < 9; col++) {
                            if (col == targetColumn) continue;
                            inventory.setItem(row * 9 + col, null);
                        }
                    }
                    player.playSound(player.getLocation(), finishSound,
                            (float) configManager.getSoundFinishVolume(), (float) configManager.getSoundFinishPitch());
                    unlockClose();
                    onFinish.accept(player, finalRewards);
                    closeLater(plugin, player, closeDelayTicks);
                    return;
                }

                for (int row = 0; row < amount; row++) {
                    for (int col = 0; col < 9; col++) {
                        CrateReward random = rewardService.randomForAnimation(rewardPool);
                        if (random == null) continue;
                        inventory.setItem(row * 9 + col, presentationService.buildSimple(random));
                    }
                }
                player.playSound(player.getLocation(), tickSound,
                        (float) configManager.getMassOpenSoundTickVolume(), (float) configManager.getMassOpenSoundTickPitch());
                elapsed += intervalTicks;
            }
        }.runTaskTimer(plugin, 0L, intervalTicks);
    }

    private Sound safeSound(String raw) {
        return pl.dcplugins.crates.util.SoundUtil.resolve(raw, Sound.UI_BUTTON_CLICK);
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
    }

    public Crate getCrate() {
        return crate;
    }
}
