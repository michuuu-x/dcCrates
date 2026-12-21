package pl.dcplugins.crates.service;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.gui.CrateOpeningGui;
import pl.dcplugins.crates.gui.CratePreviewGui;
import pl.dcplugins.crates.gui.MassOpenAnimationGui;
import pl.dcplugins.crates.gui.MassOpenConfirmGui;
import pl.dcplugins.crates.gui.MassOpenSelectGui;
import pl.dcplugins.crates.model.AnimationType;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.OpenMode;
import pl.dcplugins.crates.util.Keys;

import java.util.List;

/**
 * Podgląd skrzynki i otwieranie z jego przycisków (z animacją, bez animacji, masowo), szybkie otwieranie
 * (SHIFT + PPM) oraz otwarcie bez klucza (/crates open). Blok skrzynki może być {@code null} (podgląd
 * z komendy) - wtedy animacja WORLD zamienia się w GUI, a model nie gra animacji otwarcia.
 */
public class CratePreviewService {

    private final JavaPlugin plugin;
    private final GuiConfig guiConfig;
    private final ConfigManager configManager;
    private final MessagesManager messages;
    private final KeyService keyService;
    private final CrateOpenService openService;
    private final RewardService rewardService;
    private final RewardPresentationService presentationService;
    private final Keys keys;
    private final RollService rollService;
    private final CrateModelManager modelManager;

    public CratePreviewService(JavaPlugin plugin, GuiConfig guiConfig, ConfigManager configManager, MessagesManager messages,
                               KeyService keyService, CrateOpenService openService, RewardService rewardService,
                               RewardPresentationService presentationService, Keys keys, RollService rollService,
                               CrateModelManager modelManager) {
        this.plugin = plugin;
        this.guiConfig = guiConfig;
        this.configManager = configManager;
        this.messages = messages;
        this.keyService = keyService;
        this.openService = openService;
        this.rewardService = rewardService;
        this.presentationService = presentationService;
        this.keys = keys;
        this.rollService = rollService;
        this.modelManager = modelManager;
    }

    /** Otwiera podgląd skrzynki graczowi; przyciski otwierania działają na {@code block} (może być null). */
    public void openPreview(Player player, Crate crate, @Nullable Block block) {
        CratePreviewGui gui = new CratePreviewGui(guiConfig, presentationService, crate, player,
                (p, mode) -> handleOpenRequest(p, crate, mode, block));
        player.openInventory(gui.getInventory());
    }

    /** SHIFT + PPM: za wszystkie klucze, bez podglądu i animacji. */
    public void quickOpen(Player player, Crate crate, @Nullable Block block) {
        playModelOpen(player, crate, block);
        openService.quickOpenAll(player, crate);
    }

    /** Otwarcie bez klucza (/crates open) w trybie animacji skrzynki; WORLD bez bloku = GUI. */
    public void openFree(Player player, Crate crate) {
        if (openService.effectiveAnimationType(crate) == AnimationType.ROLL) {
            rollService.openFree(player, crate);
        } else {
            openService.openFreeWithAnimation(player, crate, null, () -> new CrateOpeningGui(plugin, guiConfig, crate));
        }
    }

    /** Animacja otwarcia modelu ModelEngine na bloku - tylko gdy gracz faktycznie ma klucz. */
    private void playModelOpen(Player player, Crate crate, @Nullable Block block) {
        if (block != null && openService.hasKey(player, crate)) {
            modelManager.playOpen(block);
        }
    }

    private void handleOpenRequest(Player player, Crate crate, OpenMode mode, @Nullable Block block) {
        boolean roll = openService.effectiveAnimationType(crate) == AnimationType.ROLL;
        switch (mode) {
            case ANIMATION -> {
                playModelOpen(player, crate, block);
                if (roll) {
                    rollService.openSingle(player, crate);
                } else {
                    openService.openWithAnimation(player, crate, block == null ? null : block.getLocation(),
                            () -> new CrateOpeningGui(plugin, guiConfig, crate));
                }
            }
            case INSTANT -> {
                playModelOpen(player, crate, block);
                openService.openInstant(player, crate);
                player.closeInventory();
            }
            case MASS -> openMassSelect(player, crate, block);
        }
    }

    private void openMassSelect(Player player, Crate crate, @Nullable Block block) {
        CrateKey key = openService.keyRequired(crate);
        int owned = key == null ? 0 : keyService.countKeys(player, key.getId());
        if (owned <= 0) {
            messages.send(player, "crate.no-key");
            return;
        }
        MassOpenSelectGui selectGui = new MassOpenSelectGui(guiConfig, keys, crate, owned, configManager.getMassOpenMaxAmount(),
                (p, amount) -> {
                    if (configManager.isMassOpenConfirmEnabled()) {
                        MassOpenConfirmGui confirmGui = new MassOpenConfirmGui(guiConfig, crate, amount,
                                (p2, confirmedAmount) -> startMassOpen(p2, crate, confirmedAmount, block),
                                cancelled -> { /* gracz zrezygnował - klucze nie zostały jeszcze pobrane */ });
                        p.openInventory(confirmGui.getInventory());
                    } else {
                        startMassOpen(p, crate, amount, block);
                    }
                });
        player.openInventory(selectGui.getInventory());
    }

    private void startMassOpen(Player player, Crate crate, int amount, @Nullable Block block) {
        playModelOpen(player, crate, block);
        if (openService.effectiveAnimationType(crate) == AnimationType.ROLL) {
            rollService.openMass(player, crate, amount);
            return;
        }
        int toOpen = openService.tryConsumeKeysForMass(player, crate, amount);
        if (toOpen <= 0) {
            return;
        }
        List<CrateReward> finalRewards = openService.rollBatch(player, crate, toOpen);
        MassOpenAnimationGui animationGui = new MassOpenAnimationGui(
                plugin, guiConfig, configManager, rewardService, presentationService, crate, finalRewards,
                (finishedPlayer, rewards) -> openService.finishMassOpen(finishedPlayer, crate, rewards),
                player
        );
        player.openInventory(animationGui.getInventory());
    }
}
