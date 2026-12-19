package pl.dcplugins.crates.listener;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.gui.CratePreviewGui;
import pl.dcplugins.crates.gui.MassOpenAnimationGui;
import pl.dcplugins.crates.gui.MassOpenConfirmGui;
import pl.dcplugins.crates.gui.MassOpenSelectGui;
import pl.dcplugins.crates.model.AnimationType;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.OpenMode;
import pl.dcplugins.crates.service.CrateOpenService;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.service.KeyService;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.service.RewardService;
import pl.dcplugins.crates.service.RollService;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.util.Keys;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BlockInteractListener implements Listener {

    private final JavaPlugin plugin;
    private final GuiConfig guiConfig;
    private final ConfigManager configManager;
    private final MessagesManager messages;
    private final CrateService crateService;
    private final KeyService keyService;
    private final CrateOpenService crateOpenService;
    private final RewardService rewardService;
    private final RewardPresentationService presentationService;
    private final Keys keys;
    private final RollService rollService;

    public BlockInteractListener(JavaPlugin plugin, GuiConfig guiConfig, ConfigManager configManager, MessagesManager messages,
                                  CrateService crateService, KeyService keyService, CrateOpenService crateOpenService,
                                  RewardService rewardService, RewardPresentationService presentationService, Keys keys,
                                  RollService rollService) {
        this.rollService = rollService;
        this.plugin = plugin;
        this.guiConfig = guiConfig;
        this.configManager = configManager;
        this.messages = messages;
        this.crateService = crateService;
        this.keyService = keyService;
        this.crateOpenService = crateOpenService;
        this.rewardService = rewardService;
        this.presentationService = presentationService;
        this.keys = keys;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getClickedBlock() == null) return;

        Crate crate = crateService.getCrateAt(event.getClickedBlock());
        if (crate == null) return;

        event.setCancelled(true);
        Player player = event.getPlayer();

        if (!player.hasPermission("dccrates.open")) {
            messages.send(player, "general.no-permission");
            if (crate.isKnockbackEnabled()) {
                applyKnockback(player, event.getClickedBlock());
            }
            return;
        }

        // Dodatkowe uprawnienie specyficzne dla tej skrzynki (dccrates.crate.<id>),
        // egzekwowane tylko gdy admin włączył je w edytorze ("Wymaganie uprawnień").
        if (crate.isPermissionRequired() && !player.hasPermission(crate.getPermissionNode())) {
            messages.send(player, "general.no-permission");
            if (crate.isKnockbackEnabled()) {
                applyKnockback(player, event.getClickedBlock());
            }
            return;
        }

        // Odrzucenie od bloku (opcjonalne, per-skrzynka): jeśli włączone, gracz bez klucza
        // w ogóle nie zobaczy podglądu skrzyni - od razu zostaje odepchnięty. Domyślnie
        // wyłączone, więc standardowo podgląd nagród jest dostępny nawet bez klucza.
        if (crate.isKnockbackEnabled() && !crateOpenService.hasKey(player, crate)) {
            messages.send(player, "crate.no-key");
            applyKnockback(player, event.getClickedBlock());
            return;
        }

        CratePreviewGui gui = new CratePreviewGui(guiConfig, presentationService, crate,
                (p, mode) -> handleOpenRequest(p, mode, event.getClickedBlock().getLocation()));
        player.openInventory(gui.getInventory());
    }

    /**
     * Odpycha gracza od bloku skrzyni (w kierunku od bloku do gracza, z dodatkowym
     * wektorem pionowym), gdy nie spełnia wymagań do otwarcia, a "Odrzucenie od bloku"
     * jest włączone dla danej skrzynki. Siła konfigurowalna w config.yml.
     */
    private void applyKnockback(Player player, org.bukkit.block.Block block) {
        org.bukkit.util.Vector blockCenter = block.getLocation().toVector().add(new org.bukkit.util.Vector(0.5, 0.5, 0.5));
        org.bukkit.util.Vector direction = player.getLocation().toVector().subtract(blockCenter);
        if (direction.lengthSquared() == 0) {
            direction = new org.bukkit.util.Vector(1, 0, 0);
        }
        direction.setY(0).normalize();

        double horizontal = configManager.getKnockbackHorizontalStrength();
        double vertical = configManager.getKnockbackVerticalStrength();
        player.setVelocity(new org.bukkit.util.Vector(direction.getX() * horizontal, vertical, direction.getZ() * horizontal));
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        Crate crate = crateService.getCrateAt(event.getBlock());
        if (crate == null) return;
        // Blok powiązany ze skrzynką jest zawsze chroniony przed zniszczeniem, niezależnie
        // od uprawnień - powiązanie można usunąć wyłącznie przez przycisk "Odepnij blok"
        // w edytorze GUI (/crates edit <id>), żeby uniknąć przypadkowej utraty skrzynki.
        event.setCancelled(true);
        messages.send(event.getPlayer(), "crate.block-protected");
    }

    private void handleOpenRequest(Player player, OpenMode mode, org.bukkit.Location blockLocation) {
        // Odczytujemy skrzynkę ponownie na podstawie aktualnie otwartego GUI gracza.
        if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof CratePreviewGui gui)) {
            return;
        }
        Crate crate = gui.getCrate();
        CrateKey key = crateOpenService.keyRequired(crate);

        boolean roll = crateOpenService.effectiveAnimationType(crate) == AnimationType.ROLL;
        switch (mode) {
            case ANIMATION -> {
                if (roll) {
                    rollService.openSingle(player, crate);
                } else {
                    crateOpenService.openWithAnimation(player, crate, gui.getInventory(), blockLocation);
                }
            }
            case INSTANT -> {
                crateOpenService.openInstant(player, crate);
                player.closeInventory();
            }
            case MASS -> {
                if (key == null) {
                    messages.send(player, "crate.no-key");
                    return;
                }
                int owned = keyService.countKeys(player, key.getId());
                if (owned <= 0) {
                    messages.send(player, "crate.no-key");
                    return;
                }
                int max = configManager.getMassOpenMaxAmount();
                MassOpenSelectGui selectGui = new MassOpenSelectGui(guiConfig, keys, crate, owned, max,
                        (p, amount) -> {
                            if (configManager.isMassOpenConfirmEnabled()) {
                                MassOpenConfirmGui confirmGui = new MassOpenConfirmGui(guiConfig, crate, amount,
                                        (p2, confirmedAmount) -> startMassOpen(p2, crate, confirmedAmount),
                                        cancelled -> { /* gracz zrezygnował - nic nie robimy, klucze nie zostały jeszcze pobrane */ }
                                );
                                p.openInventory(confirmGui.getInventory());
                            } else {
                                startMassOpen(p, crate, amount);
                            }
                        });
                player.openInventory(selectGui.getInventory());
            }
        }
    }

    private void startMassOpen(Player player, Crate crate, int amount) {
        if (crateOpenService.effectiveAnimationType(crate) == AnimationType.ROLL) {
            rollService.openMass(player, crate, amount);
            return;
        }
        int toOpen = crateOpenService.tryConsumeKeysForMass(player, crate, amount);
        if (toOpen <= 0) {
            return;
        }
        List<CrateReward> finalRewards = crateOpenService.rollBatch(crate, toOpen);
        MassOpenAnimationGui animationGui = new MassOpenAnimationGui(
                plugin, guiConfig, configManager, rewardService, presentationService, crate, finalRewards,
                (finishedPlayer, rewards) -> crateOpenService.finishMassOpen(finishedPlayer, crate, rewards),
                player
        );
        player.openInventory(animationGui.getInventory());
    }
}
