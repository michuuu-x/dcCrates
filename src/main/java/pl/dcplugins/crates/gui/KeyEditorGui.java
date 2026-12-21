package pl.dcplugins.crates.gui;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.integration.NexoHook;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.service.KeyService;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.TextUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Panel administracyjny edycji klucza: przedmiot (upuść, aby zmienić + PPM przełącza
 * stackowanie), nazwa, lore, efekt świecenia oraz przełącznik "wirtualny" (klucz jako
 * licznik w bazie danych zamiast fizycznego przedmiotu). Wszystkie teksty/lore z
 * menus/key-editor.yml, komunikaty z messages.yml.
 */
public class KeyEditorGui extends AbstractCrateGui {

    private final CrateKey key;
    private final KeyService keyService;
    private final CrateService crateService;
    /** Ikona skrzyni na liście wyboru (przedmiot modelu Nexo albo materiał bloku). */
    private final Function<Crate, ItemStack> crateIcon;
    private final MessagesManager messages;
    private final InputRequestService inputService;
    private final GuiConfig guiConfig;

    private final int slotMaterial;
    private final int slotModel;
    private final int slotVirtual;
    private final int slotLinkedCrate;
    private final int slotName;
    private final int slotLore;
    private final int slotGlow;
    private final int slotDelete;
    private final int slotBack;
    /** Powrót do listy kluczy. */
    private final Runnable onBack;
    /** Po usunięciu klucza zamknięcie menu nie może go zapisać z powrotem. */
    private boolean deleted;

    public KeyEditorGui(GuiConfig guiConfig, MessagesManager messages, InputRequestService inputService,
                         KeyService keyService, CrateService crateService, Function<Crate, ItemStack> crateIcon,
                         CrateKey key, Runnable onBack) {
        this.onBack = onBack;
        this.crateService = crateService;
        this.crateIcon = crateIcon;
        this.guiConfig = guiConfig;
        this.messages = messages;
        this.inputService = inputService;
        this.keyService = keyService;
        this.key = key;

        ConfigurationSection section = section();
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("key_name", keyService.displayName(key));

        create(TextUtil.parse(section.getString("title", "<white>Edycja klucza: <key_name>"), placeholders), section.getInt("size", 27));
        fillBorder(Material.matchMaterial(section.getString("border-material", "GRAY_STAINED_GLASS_PANE")));
        placeMainMenuButton(guiConfig, section);

        this.slotMaterial = section.getInt("slot-material", 10);
        this.slotModel = section.getInt("slot-model", 11);
        this.slotVirtual = section.getInt("slot-virtual", 15);
        this.slotLinkedCrate = section.getInt("slot-linked-crate", 16);
        this.slotName = section.getInt("slot-name", 12);
        this.slotLore = section.getInt("slot-lore", 13);
        this.slotGlow = section.getInt("slot-glow", 14);
        this.slotDelete = section.getInt("slot-delete", 26);
        this.slotBack = section.getInt("slot-back", 18);

        render();
    }

    private ConfigurationSection section() {
        return guiConfig.raw().getConfigurationSection("key-editor");
    }

    private void render() {
        renderMaterialButton();
        renderModelButton();
        renderVirtualButton();
        renderLinkedCrateButton();
        inventory.setItem(slotName, button("slot-name", Map.of(
                "value", keyService.displayName(key),
                "source", sourceLabel(key.getDisplayName() == null))));
        inventory.setItem(slotLore, button("slot-lore", Map.of(
                "amount", String.valueOf(keyService.lore(key).size()),
                "source", sourceLabel(key.getLore() == null))));
        renderGlowButton();
        inventory.setItem(slotBack, button("slot-back", Map.of()));
        inventory.setItem(slotDelete, button("slot-delete", Map.of()));
    }

    /**
     * Usuwa ostatnią linię lore. Przy lore z szablonu klucz dostaje własne lore: szablon bez ostatniej linii
     * (placeholdery zostają i dalej się podstawiają).
     */
    private void removeLastLoreLine(Player player) {
        List<String> lore = new ArrayList<>(keyService.rawLore(key));
        if (lore.isEmpty()) {
            messages.send(player, "editor.key-lore-empty");
            return;
        }
        lore.removeLast();
        key.setLore(lore);
        save(player);
        messages.send(player, "editor.key-lore-removed");
    }

    /** Etykieta źródła nazwy / lore: szablon z config.yml albo własne. */
    private String sourceLabel(boolean template) {
        return messages.raw(template ? "editor.value-template" : "editor.value-own");
    }

    private void renderMaterialButton() {
        ConfigurationSection section = section();
        String stackableLabel = key.isStackable() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        Map<String, String> placeholders = Map.of("stackable", stackableLabel);

        List<String> lore = new ArrayList<>();
        for (String line : section.getStringList("slot-material-lore")) {
            lore.add(resolve(line, placeholders));
        }

        ItemStack base = keyService.buildKeyItem(key, 1);
        ItemStack item = new ItemBuilder(base)
                .name(resolve(section.getString("slot-material-name", "<yellow>Przedmiot klucza"), placeholders))
                .lore(lore)
                .build();
        inventory.setItem(slotMaterial, item);
    }

    /** Model klucza z Nexo (-1 w slot-model = przycisk ukryty). */
    private void renderModelButton() {
        if (slotModel < 0) return;
        String model = key.getNexoId() == null ? messages.raw("editor.value-not-set") : key.getNexoId();
        String status = keyService.getNexoHook().available()
                ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        inventory.setItem(slotModel, button("slot-model", Map.of("value", model, "status", status)));
    }

    private void renderVirtualButton() {
        String label = key.isVirtual() ? messages.raw("editor.value-enabled") : messages.raw("editor.value-disabled");
        inventory.setItem(slotVirtual, button("slot-virtual", Map.of("value", label)));
    }

    private void renderLinkedCrateButton() {
        String label = key.getLinkedCrateId() == null ? messages.raw("editor.value-not-set") : key.getLinkedCrateId();
        inventory.setItem(slotLinkedCrate, button("slot-linked-crate", Map.of("value", label)));
    }

    private void renderGlowButton() {
        ConfigurationSection section = section();
        Material material = Material.matchMaterial(section.getString(
                key.isGlow() ? "slot-glow-material-on" : "slot-glow-material-off",
                key.isGlow() ? "LIME_DYE" : "GRAY_DYE"));
        String label = key.isGlow() ? section.getString("slot-glow-label-on", "WŁĄCZONY") : section.getString("slot-glow-label-off", "WYŁĄCZONY");

        String name = resolve(section.getString("slot-glow-name", "<yellow>Efekt świecenia: <value>"), Map.of("value", label));
        List<String> lore = new ArrayList<>(section.getStringList("slot-glow-lore"));

        inventory.setItem(slotGlow, new ItemBuilder(material == null ? Material.GRAY_DYE : material)
                .name(name)
                .lore(lore)
                .build());
    }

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

        if (slot == slotMaterial) {
            ItemStack cursor = event.getCursor();
            if (cursor != null && cursor.getType() != Material.AIR) {
                // Upuszczony przedmiot Nexo daje kluczowi jego wygląd (material: nexo:<id>)
                key.setMaterial(cursor.getType());
                key.setNexoId(keyService.getNexoHook().idOf(cursor));
                event.getView().setCursor(null);
                save(player);
                messages.send(player, "editor.key-material-set");
            } else {
                key.setStackable(!key.isStackable());
                save(player);
                messages.send(player, "editor.key-stackable-updated");
            }
        } else if (slot == slotModel && slotModel >= 0) {
            NexoHook nexo = keyService.getNexoHook();
            if (event.getClick() == ClickType.RIGHT) {
                key.setNexoId(null);
                save(player);
                messages.send(player, "editor.key-model-cleared");
            } else if (!nexo.available()) {
                messages.send(player, "editor.nexo-unavailable");
            } else {
                ModelSelectGui picker = new ModelSelectGui(new ModelSelectGui.Setup(guiConfig, messages, inputService,
                        ModelSelectGui.Source.NEXO, nexo.itemIds(), key.getNexoId(), nexo::item, model -> {
                            ItemStack nexoItem = nexo.item(model);
                            if (nexoItem != null) {
                                key.setMaterial(nexoItem.getType());
                            }
                            key.setNexoId(model);
                            save(player);
                            messages.send(player, "editor.key-model-saved");
                        }, null, () -> player.openInventory(inventory)));
                player.openInventory(picker.getInventory());
            }
        } else if (slot == slotVirtual) {
            key.setVirtual(!key.isVirtual());
            save(player);
            messages.send(player, "editor.key-virtual-updated");
        } else if (slot == slotLinkedCrate) {
            if (event.getClick() == ClickType.RIGHT) {
                key.setLinkedCrateId(null);
                save(player);
                messages.send(player, "editor.key-linked-crate-saved");
                return;
            }
            Map<String, Crate> crates = crateService.getAll();
            IdSelectGui picker = new IdSelectGui(guiConfig, IdSelectGui.Type.CRATE, new ArrayList<>(crates.keySet()),
                    id -> crateIcon.apply(crates.get(id)),
                    id -> crates.get(id).getDisplayName(),
                    key.getLinkedCrateId(), id -> {
                        key.setLinkedCrateId(id);
                        save(player);
                        messages.send(player, "editor.key-linked-crate-saved");
                    }, () -> player.openInventory(inventory), 0);
            player.openInventory(picker.getInventory());
        } else if (slot == slotName) {
            if (event.getClick() == ClickType.RIGHT) {
                key.setDisplayName(null);
                save(player);
                messages.send(player, "editor.key-name-template");
                return;
            }
            inputService.requestText(player, messages.raw("editor.prompt-key-name"), value -> {
                key.setDisplayName(value);
                save(player);
                messages.send(player, "editor.key-name-saved");
            });
        } else if (slot == slotLore) {
            if (event.getClick() == ClickType.SHIFT_RIGHT) {
                removeLastLoreLine(player);
                return;
            }
            if (event.getClick() == ClickType.RIGHT) {
                key.setLore(null);
                save(player);
                messages.send(player, "editor.key-lore-template");
                return;
            }
            // Pierwsza dodana linia zaczyna własne lore (zamiast szablonu)
            inputService.requestText(player, messages.raw("editor.prompt-key-lore"), value -> {
                List<String> lore = key.getLore() == null ? new ArrayList<>() : new ArrayList<>(key.getLore());
                lore.add(value);
                key.setLore(lore);
                save(player);
                messages.send(player, "editor.key-lore-added");
            });
        } else if (slot == slotGlow) {
            key.setGlow(!key.isGlow());
            save(player);
        } else if (slot == slotBack) {
            onBack.run();
        } else if (slot == slotDelete) {
            ClickType click = event.getClick();
            if (click == ClickType.DROP || click == ClickType.CONTROL_DROP) {
                deleted = true;
                keyService.getKeysConfig().remove(key.getId());
                keyService.getKeysConfig().save();
                Map<String, String> placeholders = new HashMap<>();
                placeholders.put("id", key.getId());
                messages.send(player, "key.deleted", placeholders);
                player.closeInventory();
            } else {
                messages.send(player, "editor.key-delete-requires-drop");
            }
        }
    }

    /** Każda zmiana zapisuje się od razu; zamknięcie menu zapisuje klucz jeszcze raz na wszelki wypadek. */
    @Override
    public void onClose(Player player) {
        if (deleted) return;
        keyService.getKeysConfig().put(key);
        keyService.getKeysConfig().save();
    }

    private void save(Player player) {
        keyService.getKeysConfig().put(key);
        keyService.getKeysConfig().save();
        render();
        player.openInventory(inventory);
    }

    public CrateKey getKey() {
        return key;
    }
}
