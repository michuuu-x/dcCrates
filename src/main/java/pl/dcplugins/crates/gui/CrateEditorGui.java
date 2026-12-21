package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.ModelEngineSettings;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.service.HologramManager;
import pl.dcplugins.crates.service.CrateModelManager;
import pl.dcplugins.crates.service.CrateNexoModelManager;
import pl.dcplugins.crates.service.CrateEffectsManager;
import pl.dcplugins.crates.model.AnimationType;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.service.KeyService;
import pl.dcplugins.crates.model.CrateLocation;
import pl.dcplugins.crates.service.CrateBlockBinder;
import pl.dcplugins.crates.service.CooldownService;
import pl.dcplugins.crates.service.RewardLimitService;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Panel administracyjny edycji skrzynki: nazwa, powiązany klucz, hologram, nagrody,
 * czas animacji, tryb animacji, bindowanie fizycznego bloku oraz usunięcie skrzynki.
 * Wszystkie teksty/lore przycisków pochodzą z menus/<menu>.yml (plik crate-editor), a komunikaty
 * potwierdzeń z messages.yml. Wartości tekstowe/liczbowe pobierane są przez
 * {@link InputRequestService} w oknie dialogowym.
 */
public class CrateEditorGui extends AbstractCrateGui {

    private final Crate crate;
    private final CrateService crateService;
    private final MessagesManager messages;
    private final InputRequestService inputService;
    private final GuiConfig guiConfig;
    private final ConfigManager configManager;
    private final HologramManager hologramManager;
    private final CrateModelManager crateModelManager;
    private final CrateNexoModelManager nexoModelManager;
    private final CrateEffectsManager effectsManager;
    private final RaritiesConfig raritiesConfig;
    private final RewardPresentationService presentationService;
    private final Keys keys;
    private final KeyService keyService;
    private final CrateBlockBinder binder;
    private final CooldownService cooldowns;
    private final RewardLimitService rewardLimits;
    private final int slotCooldown;

    private final int slotName;
    private final int slotKey;
    private final int slotHologram;
    private final int slotDescription;
    private final int slotRewards;
    private final int slotAnimation;
    private final int slotAnimationType;
    private final int slotRarityWeights;
    private final int slotBlockBind;
    private final int slotBlockUnbind;
    private final int slotBlockMaterial;
    private final int slotPreview;
    private final int slotCrateItem;
    private final int slotKnockback;
    private final int slotPermissionRequired;
    private final int slotOpenCommands;
    private final int slotOpenLimit;
    private final int slotModel;
    private final int slotNexoModel;
    private final int slotHologramOffset;
    private final int slotEffects;
    private final int slotDelete;
    private final int slotBack;
    /** Po usunięciu skrzynki zamknięcie menu nie może jej zapisać z powrotem. */
    private boolean deleted;
    /** Powrót do listy skrzynek. */
    private final Runnable onBack;
    /** Po kliknięciu "Materiał bloku": czeka na klik przedmiotu w ekwipunku gracza. */
    private boolean pickingBlockMaterial;

    public CrateEditorGui(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                           CrateService crateService, ConfigManager configManager, HologramManager hologramManager,
                           CrateModelManager crateModelManager, CrateNexoModelManager nexoModelManager,
                           CrateEffectsManager effectsManager,
                           RaritiesConfig raritiesConfig, RewardPresentationService presentationService,
                           Keys keys, KeyService keyService, CrateBlockBinder binder, CooldownService cooldowns,
                           RewardLimitService rewardLimits, Crate crate, Runnable onBack) {
        this.binder = binder;
        this.cooldowns = cooldowns;
        this.rewardLimits = rewardLimits;
        this.onBack = onBack;
        this.keyService = keyService;
        this.crateModelManager = crateModelManager;
        this.nexoModelManager = nexoModelManager;
        this.effectsManager = effectsManager;
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.inputService = inputService;
        this.crateService = crateService;
        this.configManager = configManager;
        this.hologramManager = hologramManager;
        this.raritiesConfig = raritiesConfig;
        this.presentationService = presentationService;
        this.keys = keys;
        this.crate = crate;

        ConfigurationSection section = section();
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("crate_name", crate.getDisplayName());

        create(TextUtil.parse(section.getString("title", "<white>Edycja: <crate_name>"), placeholders), section.getInt("size", 54));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        this.slotName = section.getInt("slot-name", 10);
        this.slotKey = section.getInt("slot-key", 11);
        this.slotHologram = section.getInt("slot-hologram", 13);
        this.slotDescription = section.getInt("slot-description", 15);
        this.slotRewards = section.getInt("slot-rewards", 14);
        this.slotAnimation = section.getInt("slot-animation", 19);
        this.slotAnimationType = section.getInt("slot-animation-type", 20);
        this.slotRarityWeights = section.getInt("slot-rarity-weights", 24);
        this.slotBlockBind = section.getInt("slot-block-bind", 21);
        this.slotBlockUnbind = section.getInt("slot-block-unbind", 22);
        this.slotBlockMaterial = section.getInt("slot-block-material", 23);
        this.slotPreview = section.getInt("slot-preview", 25);
        this.slotCrateItem = section.getInt("slot-crate-item", 16);
        this.slotKnockback = section.getInt("slot-knockback", 28);
        this.slotPermissionRequired = section.getInt("slot-permission-required", 29);
        this.slotOpenCommands = section.getInt("slot-open-commands", 30);
        this.slotOpenLimit = section.getInt("slot-open-limit", 31);
        this.slotModel = section.getInt("slot-model", 12);
        this.slotNexoModel = section.getInt("slot-nexo-model", 34);
        this.slotHologramOffset = section.getInt("slot-hologram-offset", 32);
        this.slotEffects = section.getInt("slot-effects", 33);
        this.slotCooldown = section.getInt("slot-cooldown", 37);
        this.slotDelete = section.getInt("slot-delete", 53);
        this.slotBack = section.getInt("slot-back", 45);

        render();
    }

    /**
     * Materiał bloku skrzynki z klikniętego przedmiotu w ekwipunku; musi to być blok, który da się postawić.
     * Przedmiot Nexo, który nie jest blokiem (np. mebel), zostaje modelem Nexo skrzynki, a blok jest ukrywany.
     */
    private void pickBlockMaterial(Player player, @Nullable ItemStack clicked) {
        if (clicked == null || clicked.getType().isAir()) return;
        String nexoId = clicked.getType().isBlock() ? null : nexoModelManager.idOf(clicked);
        if (nexoId != null) {
            pickingBlockMaterial = false;
            crate.setBlockMaterial(nexoModelManager.settings().hiddenBlock());
            crate.setNexoModelId(nexoId);
            nexoModelChanged("editor.block-material-nexo-model", player);
            render();
            return;
        }
        if (!clicked.getType().isBlock()) {
            messages.send(player, "editor.block-material-not-block");
            return;
        }
        pickingBlockMaterial = false;
        crate.setBlockMaterial(clicked.getType());
        crateService.save(crate);
        messages.send(player, "editor.block-material-saved");
        render();
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection("crate-editor");
    }

    /** Odświeża i ponownie otwiera edytor (np. po wpisaniu wartości w oknie dialogowym, które zamknęło menu). */
    private void refresh(Player player) {
        render();
        player.openInventory(inventory);
    }

    private void render() {
        inventory.setItem(slotName, button("slot-name", Map.of("crate_name", crate.getDisplayName())));
        inventory.setItem(slotKey, button("slot-key", Map.of("value", crate.getKeyId() == null ? messages.raw("editor.value-not-set") : crate.getKeyId())));
        inventory.setItem(slotHologram, button("slot-hologram", Map.of("amount", String.valueOf(crate.getHologramLines().size()))));
        inventory.setItem(slotDescription, button("slot-description", Map.of("amount", String.valueOf(crate.getDescription().size()))));
        inventory.setItem(slotRewards, button("slot-rewards", Map.of(
                "amount", String.valueOf(crate.getRewards().size()),
                "status", rewardsStatusLabel())));
        inventory.setItem(slotAnimation, button("slot-animation", Map.of("value",
                crate.getAnimationDurationTicks() > 0 ? String.valueOf(crate.getAnimationDurationTicks()) : messages.raw("editor.value-default"))));
        renderAnimationTypeButton();
        renderRarityWeightsButton();
        inventory.setItem(slotBlockBind, button("slot-block-bind", Map.of()));
        inventory.setItem(slotBlockUnbind, button("slot-block-unbind", Map.of()));
        inventory.setItem(slotBlockMaterial, button("slot-block-material", Map.of("value", crate.getBlockMaterial().name())));
        inventory.setItem(slotPreview, button("slot-preview", Map.of()));
        renderCrateItemButton();
        renderKnockbackButton();
        renderPermissionRequiredButton();
        renderOpenCommandsButton();
        renderOpenLimitButton();
        renderModelButton();
        renderCooldownButton();
        renderNexoModelButton();
        renderHologramOffsetButton();
        if (slotEffects >= 0) {
            inventory.setItem(slotEffects, button("slot-effects", Map.of(
                    "particles", crate.isParticlesEnabled() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled"),
                    "rewards", crate.isRewardsDisplayEnabled() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled"))));
        }
        inventory.setItem(slotDelete, button("slot-delete", Map.of()));
        inventory.setItem(slotBack, button("slot-back", Map.of()));
    }

    private void renderAnimationTypeButton() {
        inventory.setItem(slotAnimationType, button("slot-animation-type", Map.of("value", effectiveAnimationType().name())));
    }

    /** Własny tryb animacji skrzyni albo domyślny z config.yml. */
    private AnimationType effectiveAnimationType() {
        return crate.getAnimationType() != null ? crate.getAnimationType() : configManager.getDefaultAnimationType();
    }

    private void renderRarityWeightsButton() {
        Boolean override = crate.getRarityWeightsEnabled();
        String label = override == null ? messages.raw("editor.value-default")
                : (override ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled"));
        inventory.setItem(slotRarityWeights, button("slot-rarity-weights", Map.of("value", label)));
    }

    private void renderCrateItemButton() {
        ConfigurationSection s = section();
        String setLabel = crate.getCrateItem() == null ? messages.raw("editor.value-not-set") : crate.getCrateItem().getType().name();
        String stackableLabel = crate.isCrateItemStackable() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        Map<String, String> placeholders = Map.of("value", setLabel, "stackable", stackableLabel);

        List<String> lore = new ArrayList<>();
        for (String line : s.getStringList("slot-crate-item-lore")) {
            lore.add(resolve(line, placeholders));
        }

        ItemStack base;
        if (crate.getCrateItem() != null) {
            base = crate.getCrateItem().clone();
        } else {
            Material material = Material.matchMaterial(s.getString("slot-crate-item-material", "PLAYER_HEAD"));
            base = new ItemStack(material == null ? Material.PLAYER_HEAD : material);
        }

        ItemStack item = new ItemBuilder(base)
                .name(resolve(s.getString("slot-crate-item-name", "<yellow>Przedmiot skrzyni"), placeholders))
                .lore(lore)
                .build();
        inventory.setItem(slotCrateItem, item);
    }

    private void renderKnockbackButton() {
        String label = crate.isKnockbackEnabled() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        inventory.setItem(slotKnockback, button("slot-knockback", Map.of("value", label)));
    }

    private void renderPermissionRequiredButton() {
        String label = crate.isPermissionRequired() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        inventory.setItem(slotPermissionRequired, button("slot-permission-required",
                Map.of("value", label, "permission", crate.getPermissionNode())));
    }

    private void renderOpenCommandsButton() {
        inventory.setItem(slotOpenCommands, button("slot-open-commands", Map.of("amount", String.valueOf(crate.getOpenCommands().size()))));
    }

    /** Model ModelEngine (-1 w slot-model = przycisk ukryty, np. na serwerze bez ModelEngine). */
    private void renderModelButton() {
        if (slotModel < 0) return;
        String model = crate.getModelId() == null ? messages.raw("editor.value-not-set") : crate.getModelId();
        String status = crateModelManager.available() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        ModelEngineSettings settings = crateModelManager.settingsFor(crate);
        String none = messages.raw("editor.value-not-set");
        inventory.setItem(slotModel, button("slot-model", Map.of(
                "value", model,
                "yaw", String.valueOf(crate.getModelYaw()),
                "status", status,
                "idle", settings.idleAnimation().isEmpty() ? none : settings.idleAnimation(),
                "open", settings.openAnimation().isEmpty() ? none : settings.openAnimation())));
    }

    /** Model Nexo (-1 w slot-nexo-model = przycisk ukryty). */
    private void renderNexoModelButton() {
        if (slotNexoModel < 0) return;
        String model = crate.getNexoModelId() == null ? messages.raw("editor.value-not-set") : crate.getNexoModelId();
        String status = nexoModelManager.available() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        inventory.setItem(slotNexoModel, button("slot-nexo-model", Map.of(
                "value", model,
                "yaw", String.valueOf(crate.getNexoModelYaw()),
                "status", status)));
    }

    /** Klik - lista przedmiotów Nexo, SHIFT + klik - obrót, prawy klik - usunięcie modelu. */
    private void handleNexoModelClick(ClickType click, Player player) {
        if (click == ClickType.RIGHT) {
            crate.setNexoModelId(null);
            nexoModelChanged("editor.nexo-model-cleared", player);
            renderNexoModelButton();
        } else if (click == ClickType.SHIFT_LEFT) {
            crate.setNexoModelYaw(crate.getNexoModelYaw() + nexoModelManager.settings().yawStep());
            nexoModelChanged("editor.nexo-model-yaw-updated", player);
            renderNexoModelButton();
        } else if (!nexoModelManager.available()) {
            messages.send(player, "editor.nexo-unavailable");
        } else {
            ModelSelectGui picker = new ModelSelectGui(new ModelSelectGui.Setup(guiConfig, messages, inputService,
                    ModelSelectGui.Source.NEXO, nexoModelManager.modelIds(), crate.getNexoModelId(),
                    nexoModelManager::item,
                    model -> {
                        crate.setNexoModelId(model);
                        nexoModelChanged("editor.nexo-model-saved", player);
                        refresh(player);
                    },
                    null, () -> refresh(player)));
            player.openInventory(picker.getInventory());
        }
    }

    /** Po zmianie modelu Nexo: zapis i postawienie modelu od nowa na wszystkich blokach skrzynki. */
    private void nexoModelChanged(String messagePath, Player player) {
        crateService.save(crate);
        nexoModelManager.refreshCrate(crate.getId());
        messages.send(player, messagePath);
    }

    /** Lista modeli ModelEngine: klik ustawia model, SHIFT + PPM otwiera listę jego animacji. */
    private void openModelPicker(Player player) {
        ModelSelectGui picker = new ModelSelectGui(new ModelSelectGui.Setup(guiConfig, messages, inputService,
                ModelSelectGui.Source.MODELENGINE, crateModelManager.modelIds(), crate.getModelId(), null,
                model -> {
                    useModel(model);
                    modelChanged("editor.model-saved", player);
                    refresh(player);
                },
                (model, backToModels) -> openAnimationPicker(player, model, backToModels, 0),
                () -> refresh(player)));
        player.openInventory(picker.getInventory());
    }

    /**
     * Lista animacji modelu: klik - animacja bezczynności, PPM - animacja otwarcia, SHIFT + LPM - czyści
     * wybór animacji. Wyróżnione są animacje,
     * których skrzynka używałaby z tym modelem (dla innego modelu niż obecny - te z config.yml).
     */
    private void openAnimationPicker(Player player, String model, Runnable backToModels, int page) {
        ModelEngineSettings settings = crateModelManager.settingsFor(model.equals(crate.getModelId()) ? crate : null);
        AnimationSelectGui picker = new AnimationSelectGui(guiConfig, model, crateModelManager.animationIds(model),
                settings.idleAnimation(), settings.openAnimation(),
                (animation, animationPage) -> {
                    pickAnimation(player, model, animation, false);
                    openAnimationPicker(player, model, backToModels, animationPage);
                },
                (animation, animationPage) -> {
                    pickAnimation(player, model, animation, true);
                    openAnimationPicker(player, model, backToModels, animationPage);
                },
                (animation, animationPage) -> {
                    clearAnimation(player, model, animation);
                    openAnimationPicker(player, model, backToModels, animationPage);
                },
                backToModels, page);
        player.openInventory(picker.getInventory());
    }

    /** Ustawia animację bezczynności albo otwarcia (i model, jeśli to inny model). */
    private void pickAnimation(Player player, String model, String animation, boolean open) {
        useModel(model);
        if (open) {
            crate.setModelOpenAnimation(animation);
        } else {
            crate.setModelIdleAnimation(animation);
        }
        crateService.save(crate);
        crateModelManager.respawnCrate(crate.getId());
        String message = open ? "editor.model-open-animation-saved" : "editor.model-idle-animation-saved";
        messages.send(player, message, Map.of("animation", animation, "model", model));
    }

    /**
     * Wyłącza animację dla skrzynki (bezczynność i/lub otwarcie, jeśli skrzynka jej używa - także gdy
     * pochodzi z config.yml): skrzynka zapamiętuje "brak animacji". Animacja nieużywana niczego nie zmienia.
     */
    private void clearAnimation(Player player, String model, String animation) {
        if (!model.equals(crate.getModelId())) return;
        ModelEngineSettings settings = crateModelManager.settingsFor(crate);
        boolean idle = animation.equals(settings.idleAnimation());
        boolean open = animation.equals(settings.openAnimation());
        if (!idle && !open) return;
        if (idle) crate.setModelIdleAnimation("");
        if (open) crate.setModelOpenAnimation("");
        crateService.save(crate);
        crateModelManager.respawnCrate(crate.getId());
        messages.send(player, "editor.model-animation-cleared", Map.of("animation", animation, "model", model));
    }

    /** Zmiana modelu kasuje animacje wybrane dla poprzedniego (nowy model może ich nie mieć). */
    private void useModel(String model) {
        if (!model.equals(crate.getModelId())) {
            crate.setModelId(model);
            crate.setModelIdleAnimation(null);
            crate.setModelOpenAnimation(null);
        }
    }

    /** Po zmianie modelu: zapis i odświeżenie modeli na wszystkich blokach tej skrzynki. */
    private void modelChanged(String messagePath, Player player) {
        crateService.save(crate);
        crateModelManager.respawnCrate(crate.getId());
        messages.send(player, messagePath);
    }

    /** Offset hologramu tej skrzynki (-1 w slot-hologram-offset = przycisk ukryty). */
    private void renderHologramOffsetButton() {
        if (slotHologramOffset < 0) return;
        Vector offset = hologramManager.offsetFor(crate);
        String source = crate.getHologramOffset() == null ? messages.raw("editor.value-default") : messages.raw("editor.value-own");
        inventory.setItem(slotHologramOffset, button("slot-hologram-offset", Map.of(
                "x", String.valueOf(offset.getX()),
                "y", String.valueOf(offset.getY()),
                "z", String.valueOf(offset.getZ()),
                "source", source)));
    }

    /** Pyta w oknie dialogowym o jedną oś offsetu hologramu; pozostałe osie zostają (pierwszy raz - z config.yml). */
    private void requestHologramOffsetAxis(Player player, String axis) {
        inputService.requestNumber(player, messages.raw("editor.prompt-hologram-offset-" + axis), value -> {
            Vector offset = hologramManager.offsetFor(crate);
            switch (axis) {
                case "x" -> offset.setX(value);
                case "y" -> offset.setY(value);
                default -> offset.setZ(value);
            }
            crate.setHologramOffset(offset);
            hologramOffsetChanged(player, "editor.hologram-offset-saved");
            refresh(player);
        });
    }

    private void hologramOffsetChanged(Player player, String messagePath) {
        crateService.save(crate);
        hologramManager.respawnCrate(crate.getId());
        messages.send(player, messagePath);
    }

    /** Cooldowny skrzynki zapisywane w bazie: globalny (LPM) i gracza (PPM). */
    private void renderCooldownButton() {
        if (slotCooldown < 0 || slotCooldown >= inventory.getSize()) return;
        inventory.setItem(slotCooldown, button("slot-cooldown", Map.of(
                "global", cooldowns.describe(crate.getCooldownGlobal()),
                "player", cooldowns.describe(crate.getCooldownPlayer()))));
    }

    private void renderOpenLimitButton() {
        String status = crate.isOpenLimitEnabled() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        inventory.setItem(slotOpenLimit, button("slot-open-limit", Map.of(
                "status", status,
                "cooldown", String.valueOf(crate.getOpenLimitCooldownSeconds()),
                "amount", String.valueOf(crate.getOpenLimitAmount()))));
    }

    /**
     * Prosta walidacja puli nagród skrzynki - obecnie sprawdza tylko, czy pula nie jest
     * pusta (bez nagród skrzynia nie może nic wylosować).
     */
    private String rewardsStatusLabel() {
        return crate.getRewards().isEmpty() ? messages.raw("editor.rewards-status-empty") : messages.raw("editor.rewards-status-ok");
    }

    /**
     * Buduje przycisk na podstawie sekcji {@code <prefix>-material}, {@code <prefix>-name}
     * i {@code <prefix>-lore} z menus/crate-editor.yml, podstawiając podane placeholdery w nazwie i lore.
     */
    private ItemStack button(String prefix, Map<String, String> placeholders) {
        ConfigurationSection section = section();
        Material material = Material.matchMaterial(section.getString(prefix + "-material", "STONE"));
        String name = resolve(section.getString(prefix + "-name", prefix), placeholders);

        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList(prefix + "-lore")) {
            lore.add(resolve(line, placeholders));
        }

        return new ItemBuilder(material == null ? Material.STONE : material)
                .name(name)
                .lore(lore)
                .build();
    }

    private String resolve(String raw, Map<String, String> placeholders) {
        String result = raw;
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            result = result.replace("<" + entry.getKey() + ">", entry.getValue());
        }
        return result;
    }

    @Override
    public void onClick(InventoryClickEvent event, Player player) {
        event.setCancelled(true);
        int slot = event.getRawSlot();

        if (slot == slotName) {
            inputService.requestText(player, messages.raw("editor.prompt-crate-name"), value -> {
                crate.setDisplayName(value);
                crateService.save(crate);
                messages.send(player, "editor.name-saved");
                refresh(player);
            });
        } else if (slot == slotKey) {
            Map<String, CrateKey> allKeys = keyService.getKeysConfig().getKeys();
            IdSelectGui picker = new IdSelectGui(guiConfig, IdSelectGui.Type.KEY, new ArrayList<>(allKeys.keySet()),
                    id -> keyService.buildKeyItem(allKeys.get(id), 1),
                    id -> keyService.displayName(allKeys.get(id)),
                    crate.getKeyId(), id -> {
                        crate.setKeyId(id);
                        crateService.save(crate);
                        messages.send(player, "editor.key-saved");
                        refresh(player);
                    }, () -> refresh(player), 0);
            player.openInventory(picker.getInventory());
        } else if (slot == slotHologram) {
            HologramLinesGui hologramLinesGui = new HologramLinesGui(guiConfig, messages, inputService, crateService, hologramManager, keys, crate,
                    () -> {
                        render();
                        player.openInventory(inventory);
                    });
            player.openInventory(hologramLinesGui.getInventory());
        } else if (slot == slotDescription) {
            CrateDescriptionGui descriptionGui = new CrateDescriptionGui(guiConfig, messages, inputService, keys,
                    crate.getDisplayName(), crate.getDescription(), () -> crateService.save(crate),
                    () -> {
                        render();
                        player.openInventory(inventory);
                    });
            player.openInventory(descriptionGui.getInventory());
        } else if (slot == slotRewards) {
            RewardListGui rewardListGui = new RewardListGui(guiConfig, messages, inputService, crateService,
                    raritiesConfig, presentationService, keys, cooldowns, rewardLimits, crate,
                    () -> {
                        render();
                        player.openInventory(inventory);
                    });
            player.openInventory(rewardListGui.getInventory());
        } else if (slot == slotAnimationType) {
            List<InputRequestService.Choice> choices = new ArrayList<>();
            for (AnimationType type : AnimationType.values()) {
                choices.add(new InputRequestService.Choice(type.name(), type.name(),
                        messages.raw("choice-info.animation-type." + type.name())));
            }
            // bez opcji "domyślny" - dublowała tryb z config.yml; skrzynia bez własnego trybu ma podświetlony domyślny
            inputService.requestChoice(player, messages.raw("input.prompt-animation-type"), choices,
                    effectiveAnimationType().name(), id -> {
                        crate.setAnimationType(AnimationType.valueOf(id));
                        crateService.save(crate);
                        refresh(player);
                    });
        } else if (slot == slotRarityWeights) {
            List<InputRequestService.Choice> choices = List.of(
                    new InputRequestService.Choice(InputRequestService.DEFAULT_CHOICE, messages.raw("editor.value-default"),
                            messages.raw("choice-info.default")),
                    new InputRequestService.Choice("true", messages.raw("editor.value-enabled"),
                            messages.raw("choice-info.rarity-weights.enabled")),
                    new InputRequestService.Choice("false", messages.raw("editor.value-disabled"),
                            messages.raw("choice-info.rarity-weights.disabled")));
            Boolean current = crate.getRarityWeightsEnabled();
            inputService.requestChoice(player, messages.raw("input.prompt-rarity-weights"), choices,
                    current == null ? InputRequestService.DEFAULT_CHOICE : current.toString(), id -> {
                        crate.setRarityWeightsEnabled(id.equals(InputRequestService.DEFAULT_CHOICE) ? null : Boolean.valueOf(id));
                        crateService.save(crate);
                        messages.send(player, "editor.rarity-weights-updated");
                        refresh(player);
                    });
        } else if (slot == slotAnimation) {
            inputService.requestNumber(player, messages.raw("editor.prompt-animation-duration"), value -> {
                crate.setAnimationDurationTicks(value.intValue());
                crateService.save(crate);
                messages.send(player, "editor.animation-duration-saved");
                refresh(player);
            });
        } else if (slot == slotBlockBind) {
            org.bukkit.block.Block target = binder.target(player);
            if (target == null) {
                messages.send(player, "crate.block-not-found");
                return;
            }
            boolean bound = binder.bind(target, crate);
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("id", crate.getId());
            messages.send(player, bound ? "crate.bound" : "crate.block-already-bound", placeholders);
        } else if (slot == slotBlockUnbind) {
            org.bukkit.block.Block target = binder.target(player);
            if (target == null || crateService.getCrateAt(target) == null) {
                messages.send(player, "crate.block-not-bound");
                return;
            }
            CrateLocation location = new CrateLocation(target.getWorld().getName(), target.getX(), target.getY(), target.getZ(), crate.getId());
            crateModelManager.remove(location);
            crateService.unbindBlock(target);
            hologramManager.remove(location);
            messages.send(player, "crate.unbound");
        } else if (slot == slotBlockMaterial) {
            // Następny klik w ekwipunek gracza (dolna część okna) wybiera materiał bloku
            pickingBlockMaterial = true;
            messages.send(player, "editor.pick-block-material");
        } else if (slot >= inventory.getSize()) {
            if (pickingBlockMaterial) pickBlockMaterial(player, event.getCurrentItem());
        } else if (slot == slotPreview) {
            CratePreviewGui previewGui = new CratePreviewGui(guiConfig, presentationService, crate, player,
                    (p, mode) -> messages.send(p, "editor.preview-only"));
            player.openInventory(previewGui.getInventory());
        } else if (slot == slotCrateItem) {
            ItemStack cursor = event.getCursor();
            if (cursor != null && cursor.getType() != Material.AIR) {
                crate.setCrateItem(cursor.clone());
                crateService.save(crate);
                messages.send(player, "editor.crate-item-set");
                event.getView().setCursor(null);
                renderCrateItemButton();
            } else {
                crate.setCrateItemStackable(!crate.isCrateItemStackable());
                crateService.save(crate);
                messages.send(player, "editor.crate-item-stackable-updated");
                renderCrateItemButton();
            }
        } else if (slot == slotKnockback) {
            crate.setKnockbackEnabled(!crate.isKnockbackEnabled());
            crateService.save(crate);
            messages.send(player, "editor.knockback-updated");
            renderKnockbackButton();
        } else if (slot == slotPermissionRequired) {
            crate.setPermissionRequired(!crate.isPermissionRequired());
            crateService.save(crate);
            messages.send(player, "editor.permission-required-updated");
            renderPermissionRequiredButton();
        } else if (slot == slotOpenCommands) {
            CrateCommandsGui commandsGui = new CrateCommandsGui(guiConfig, messages, inputService, crateService, keys, crate,
                    () -> {
                        render();
                        player.openInventory(inventory);
                    });
            player.openInventory(commandsGui.getInventory());
        } else if (slot == slotCooldown && slotCooldown >= 0) {
            boolean playerScope = event.getClick().isRightClick();
            CooldownPicker.pick(player, inputService, messages,
                    playerScope ? crate.getCooldownPlayer() : crate.getCooldownGlobal(), rule -> {
                        if (playerScope) crate.setCooldownPlayer(rule); else crate.setCooldownGlobal(rule);
                        crateService.save(crate);
                        messages.send(player, "editor.crate-cooldown-updated");
                        refresh(player);
                    });
        } else if (slot == slotOpenLimit) {
            ClickType click = event.getClick();
            if (click == ClickType.SHIFT_LEFT) {
                inputService.requestNumber(player, messages.raw("editor.prompt-open-limit-cooldown"), value -> {
                    crate.setOpenLimitCooldownSeconds(value.intValue());
                    crateService.save(crate);
                    messages.send(player, "editor.open-limit-cooldown-updated");
                    refresh(player);
                });
            } else if (click == ClickType.RIGHT) {
                inputService.requestNumber(player, messages.raw("editor.prompt-open-limit-amount"), value -> {
                    crate.setOpenLimitAmount(value.intValue());
                    crateService.save(crate);
                    messages.send(player, "editor.open-limit-amount-updated");
                    refresh(player);
                });
            } else {
                crate.setOpenLimitEnabled(!crate.isOpenLimitEnabled());
                crateService.save(crate);
                messages.send(player, "editor.open-limit-enabled-updated");
                renderOpenLimitButton();
            }
        } else if (slot == slotModel && slotModel >= 0) {
            ClickType click = event.getClick();
            if (click == ClickType.RIGHT) {
                crate.setModelId(null);
                crate.setModelIdleAnimation(null);
                crate.setModelOpenAnimation(null);
                modelChanged("editor.model-cleared", player);
                renderModelButton();
            } else if (click == ClickType.SHIFT_LEFT) {
                crate.setModelYaw(crate.getModelYaw() + configManager.getModelEngineSettings().yawStep());
                modelChanged("editor.model-yaw-updated", player);
                renderModelButton();
            } else if (!crateModelManager.available()) {
                messages.send(player, "editor.model-unavailable");
            } else {
                openModelPicker(player);
            }
        } else if (slot == slotNexoModel && slotNexoModel >= 0) {
            handleNexoModelClick(event.getClick(), player);
        } else if (slot == slotEffects && slotEffects >= 0) {
            CrateEffectsGui effectsGui = new CrateEffectsGui(guiConfig, messages, crateService, effectsManager, inputService, crate,
                    () -> refresh(player));
            player.openInventory(effectsGui.getInventory());
        } else if (slot == slotHologramOffset && slotHologramOffset >= 0) {
            switch (event.getClick()) {
                case LEFT -> requestHologramOffsetAxis(player, "y");
                case SHIFT_LEFT -> requestHologramOffsetAxis(player, "x");
                case RIGHT -> requestHologramOffsetAxis(player, "z");
                case SHIFT_RIGHT -> {
                    crate.setHologramOffset(null);
                    hologramOffsetChanged(player, "editor.hologram-offset-reset");
                    renderHologramOffsetButton();
                }
                default -> { }
            }
        } else if (slot == slotDelete) {
            deleted = true;
            List<CrateLocation> removedLocations = crateService.unbindAllForCrate(crate.getId());
            for (CrateLocation location : removedLocations) {
                hologramManager.remove(location);
                crateModelManager.remove(location);
            }
            crateService.delete(crate.getId());
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("id", crate.getId());
            messages.send(player, "crate.deleted", placeholders);
            player.closeInventory();
        } else if (slot == slotBack) {
            onBack.run();
        }
    }

    /** Każda zmiana zapisuje się od razu; zamknięcie menu zapisuje skrzynkę jeszcze raz na wszelki wypadek. */
    @Override
    public void onClose(Player player) {
        if (deleted) return;
        crateService.save(crate);
    }

    public Crate getCrate() {
        return crate;
    }
}
