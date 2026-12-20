package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.EffectsSettings;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.ParticleShape;
import pl.dcplugins.crates.service.CrateEffectsManager;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Efekty skrzyni: cząsteczki wokół bloku (włącznik, kształt, cząsteczka) i krążące nad blokiem
 * nagrody (włącznik, liczba). Wygląd i sloty z menus/crate-effects.yml, ustawienia ogólne
 * z sekcji "effects" w config.yml. Każda zmiana zapisuje się od razu.
 */
public class CrateEffectsGui extends AbstractCrateGui {

    private final GuiConfig guiConfig;
    private final MessagesManager messages;
    private final CrateService crateService;
    private final CrateEffectsManager effectsManager;
    private final InputRequestService inputService;
    private final Crate crate;
    private final Runnable onBack;

    private final int slotParticles;
    private final int slotShape;
    private final int slotParticle;
    private final int slotRewards;
    private final int slotRewardsCount;
    private final int slotBack;

    public CrateEffectsGui(GuiConfig guiConfig, MessagesManager messages, CrateService crateService,
                           CrateEffectsManager effectsManager, InputRequestService inputService,
                           Crate crate, Runnable onBack) {
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.crateService = crateService;
        this.effectsManager = effectsManager;
        this.inputService = inputService;
        this.crate = crate;
        this.onBack = onBack;

        ConfigurationSection section = section();
        create(TextUtil.parse(section.getString("title", "<black>Efekty skrzyni"), Map.of("crate_name", crate.getDisplayName())),
                section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "BLACK_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        this.slotParticles = section.getInt("slot-particles", 10);
        this.slotShape = section.getInt("slot-shape", 11);
        this.slotParticle = section.getInt("slot-particle", 12);
        this.slotRewards = section.getInt("slot-rewards", 14);
        this.slotRewardsCount = section.getInt("slot-rewards-count", 15);
        this.slotBack = section.getInt("slot-back", 18);

        render();
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection("crate-effects");
    }

    private void render() {
        String particlesStatus = status(crate.isParticlesEnabled());
        set(slotParticles, toggle("slot-particles", crate.isParticlesEnabled(), Map.of("status", particlesStatus)));
        set(slotShape, button("slot-shape", Map.of(
                "value", effectsManager.shapeFor(crate).name(),
                "source", source(crate.getParticleShape() == null))));
        set(slotParticle, button("slot-particle", Map.of(
                "value", effectsManager.particleFor(crate).name(),
                "source", source(EffectsSettings.parseParticle(crate.getParticle()) == null))));
        set(slotRewards, toggle("slot-rewards", crate.isRewardsDisplayEnabled(),
                Map.of("status", status(crate.isRewardsDisplayEnabled()))));
        set(slotRewardsCount, button("slot-rewards-count", Map.of(
                "value", String.valueOf(effectsManager.rewardsCountFor(crate)),
                "max", String.valueOf(effectsManager.settings().rewardsMaxCount()),
                "source", source(crate.getRewardsDisplayCount() <= 0))));
        set(slotBack, button("slot-back", Map.of()));
    }

    /** Slot -1 albo spoza menu = przycisk ukryty. */
    private void set(int slot, ItemStack item) {
        if (slot >= 0 && slot < inventory.getSize()) inventory.setItem(slot, item);
    }

    private String status(boolean enabled) {
        return messages.raw(enabled ? "editor.value-enabled" : "editor.value-disabled");
    }

    private String source(boolean fromConfig) {
        return messages.raw(fromConfig ? "editor.value-default" : "editor.value-own");
    }

    /** Przełącznik: materiał {@code <prefix>-material-on} albo {@code -off}. */
    private ItemStack toggle(String prefix, boolean enabled, Map<String, String> placeholders) {
        Material material = Material.matchMaterial(section().getString(prefix + (enabled ? "-material-on" : "-material-off"), "STONE"));
        return build(material, prefix, placeholders);
    }

    private ItemStack button(String prefix, Map<String, String> placeholders) {
        return build(Material.matchMaterial(section().getString(prefix + "-material", "STONE")), prefix, placeholders);
    }

    private ItemStack build(Material material, String prefix, Map<String, String> placeholders) {
        ConfigurationSection section = section();
        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList(prefix + "-lore")) {
            lore.add(resolve(line, placeholders));
        }
        return new ItemBuilder(material == null ? Material.STONE : material)
                .name(resolve(section.getString(prefix + "-name", prefix), placeholders))
                .lore(lore)
                .build();
    }

    private static String resolve(String raw, Map<String, String> placeholders) {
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
        ClickType click = event.getClick();

        if (slot == slotBack) {
            onBack.run();
            return;
        }
        if (slot == slotParticles) {
            crate.setParticlesEnabled(!crate.isParticlesEnabled());
            changed(player, "editor.effects-particles-updated");
        } else if (slot == slotShape) {
            List<InputRequestService.Choice> choices = withDefault();
            for (ParticleShape shape : ParticleShape.values()) {
                choices.add(new InputRequestService.Choice(shape.name(), shape.name()));
            }
            String current = crate.getParticleShape() == null ? InputRequestService.DEFAULT_CHOICE
                    : effectsManager.shapeFor(crate).name();
            inputService.requestChoice(player, messages.raw("input.prompt-shape"), choices, current, id -> {
                crate.setParticleShape(id.equals(InputRequestService.DEFAULT_CHOICE) ? null : ParticleShape.fromString(id));
                changed(player, "editor.effects-shape-updated");
            });
        } else if (slot == slotParticle) {
            List<InputRequestService.Choice> choices = withDefault();
            for (Particle particle : effectsManager.settings().particleTypes()) {
                choices.add(new InputRequestService.Choice(particle.name(), particle.name()));
            }
            String current = EffectsSettings.parseParticle(crate.getParticle()) == null ? InputRequestService.DEFAULT_CHOICE
                    : effectsManager.particleFor(crate).name();
            inputService.requestChoice(player, messages.raw("input.prompt-particle"), choices, current, id -> {
                crate.setParticle(id.equals(InputRequestService.DEFAULT_CHOICE) ? null : id);
                changed(player, "editor.effects-particle-updated");
            });
        } else if (slot == slotRewards) {
            if (!crate.isRewardsDisplayEnabled() && crate.getRewards().isEmpty()) {
                messages.send(player, "editor.effects-rewards-empty");
                return;
            }
            crate.setRewardsDisplayEnabled(!crate.isRewardsDisplayEnabled());
            changed(player, "editor.effects-rewards-updated");
        } else if (slot == slotRewardsCount) {
            if (click == ClickType.SHIFT_RIGHT) {
                crate.setRewardsDisplayCount(-1);
                changed(player, "editor.effects-rewards-count-updated");
                return;
            }
            int max = effectsManager.settings().rewardsMaxCount();
            inputService.requestRange(player, messages.raw("input.prompt-rewards-count"), 1, max,
                    effectsManager.rewardsCountFor(crate), value -> {
                        crate.setRewardsDisplayCount(Math.clamp(value, 1, Math.max(1, max)));
                        changed(player, "editor.effects-rewards-count-updated");
                    });
        }
    }

    /** Lista opcji okna wyboru zaczynająca się od "domyślny (z config.yml)". */
    private List<InputRequestService.Choice> withDefault() {
        List<InputRequestService.Choice> choices = new ArrayList<>();
        choices.add(new InputRequestService.Choice(InputRequestService.DEFAULT_CHOICE, messages.raw("editor.value-default")));
        return choices;
    }

    /** Zapisuje zmianę i odświeża menu; otwiera je ponownie, gdy zamknęło je okno dialogowe. */
    private void changed(Player player, String messagePath) {
        crateService.save(crate);
        effectsManager.refreshCrate(crate.getId());
        messages.send(player, messagePath);
        render();
        if (player.getOpenInventory().getTopInventory() != inventory) player.openInventory(inventory);
    }
}
