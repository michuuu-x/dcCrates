package pl.dcplugins.crates.service;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.CratesConfig;
import pl.dcplugins.crates.config.KeysConfig;
import pl.dcplugins.crates.integration.NexoHook;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.model.VirtualKeyRepository;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Zarządza kluczami - zarówno fizycznymi (zwykłe przedmioty w ekwipunku, oznaczone
 * przez PDC), jak i "wirtualnymi" ({@link CrateKey#isVirtual()}), przechowywanymi jako
 * licznik w bazie danych per gracz. Cała reszta pluginu (CrateOpenService, komendy)
 * korzysta wyłącznie z tej klasy i nie musi wiedzieć, którego rodzaju klucz obsługuje -
 * rozgałęzienie logiki jest w pełni ukryte tutaj.
 */
public class KeyService {

    /** Przestrzeń nazw danych (PDC), po których Nexo rozpoznaje swoje przedmioty. */
    private static final String NEXO_NAMESPACE = "nexo";

    private final KeysConfig keysConfig;
    private final Keys keys;
    private final VirtualKeyRepository virtualKeyRepository;
    private final NexoHook nexoHook;
    private final ConfigManager configManager;
    private final CratesConfig cratesConfig;

    public KeyService(KeysConfig keysConfig, Keys keys, VirtualKeyRepository virtualKeyRepository, NexoHook nexoHook,
                      ConfigManager configManager, CratesConfig cratesConfig) {
        this.keysConfig = keysConfig;
        this.keys = keys;
        this.virtualKeyRepository = virtualKeyRepository;
        this.nexoHook = nexoHook;
        this.configManager = configManager;
        this.cratesConfig = cratesConfig;
    }

    /** Nazwa klucza: własna z edytora albo szablon key-template.name z config.yml. */
    public String displayName(CrateKey key) {
        String raw = key.getDisplayName() != null ? key.getDisplayName() : configManager.getKeyTemplateName();
        return applyTemplate(raw, key);
    }

    /** Lore klucza przed podstawieniem placeholderów: własne albo szablon key-template.lore. */
    public List<String> rawLore(CrateKey key) {
        return key.getLore() != null ? key.getLore() : configManager.getKeyTemplateLore();
    }

    /** Lore klucza: własne z edytora albo szablon key-template.lore z config.yml. */
    public List<String> lore(CrateKey key) {
        List<String> raw = rawLore(key);
        List<String> lines = new ArrayList<>(raw.size());
        for (String line : raw) {
            lines.add(applyTemplate(line, key));
        }
        return lines;
    }

    /** Placeholdery szablonu: {@code <key_id>} i {@code <crate_name>} (bez powiązanej skrzyni - ID klucza). */
    private String applyTemplate(String raw, CrateKey key) {
        Crate crate = key.getLinkedCrateId() == null ? null : cratesConfig.get(key.getLinkedCrateId());
        String crateName = crate != null ? crate.getDisplayName() : key.getId();
        return raw.replace("<key_id>", key.getId()).replace("<crate_name>", crateName);
    }

    public NexoHook getNexoHook() {
        return nexoHook;
    }

    public ItemStack buildKeyItem(CrateKey key, int amount) {
        return new ItemBuilder(baseItem(key))
                .name(displayName(key))
                .lore(lore(key))
                .glow(key.isGlow())
                .amount(amount)
                .maxStackSize(key.isStackable() ? null : 1)
                .pdc(keys.keyId, PersistentDataType.STRING, key.getId())
                .build();
    }

    /**
     * Podstawa przedmiotu klucza: przy {@code material: nexo:<id>} materiał i wszystkie komponenty przedmiotu
     * Nexo (model, tekstura, kolor...) bez danych Nexo (PDC {@code nexo:*}), żeby Nexo nie traktowało klucza jak
     * swojego przedmiotu i go nie podmieniało. Bez Nexo (albo przy nieznanym id) - materiał zapasowy klucza.
     */
    private ItemStack baseItem(CrateKey key) {
        ItemStack nexoItem = nexoHook.item(key.getNexoId());
        if (nexoItem == null) {
            return ItemStack.of(key.getMaterial());
        }
        ItemStack base = nexoItem.clone();
        base.setAmount(1);
        base.editPersistentDataContainer(pdc -> {
            for (NamespacedKey dataKey : Set.copyOf(pdc.getKeys())) {
                if (dataKey.getNamespace().equals(NEXO_NAMESPACE)) pdc.remove(dataKey);
            }
        });
        return base;
    }

    /**
     * ID przedmiotu Nexo, który wygląda jak ten przedmiot: sam przedmiot Nexo albo klucz dcCrates z
     * {@code material: nexo:<id>} (klucz nie ma danych Nexo, więc Nexo go nie rozpoznaje). {@code null} - zwykły przedmiot.
     */
    public String nexoIdOf(ItemStack item) {
        String nexoId = nexoHook.idOf(item);
        if (nexoId != null) return nexoId;
        String keyId = getKeyIdFromItem(item);
        CrateKey key = keyId != null ? keysConfig.get(keyId) : null;
        return key != null ? key.getNexoId() : null;
    }

    public String getKeyIdFromItem(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer().get(keys.keyId, PersistentDataType.STRING);
    }

    /**
     * Zlicza liczbę kluczy danego typu posiadanych przez gracza - w ekwipunku dla
     * kluczy fizycznych, lub z bazy danych dla kluczy wirtualnych.
     */
    public int countKeys(Player player, String keyId) {
        CrateKey key = keysConfig.get(keyId);
        if (key != null && key.isVirtual()) {
            return virtualKeyRepository.getAmount(player.getUniqueId(), keyId);
        }
        int total = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item == null) continue;
            if (keyId.equals(getKeyIdFromItem(item))) {
                total += item.getAmount();
            }
        }
        return total;
    }

    /**
     * Usuwa (konsumuje) podaną liczbę kluczy posiadanych przez gracza. Zwraca true,
     * jeśli udało się usunąć wymaganą ilość.
     */
    public boolean removeKeys(Player player, String keyId, int amount) {
        CrateKey key = keysConfig.get(keyId);
        if (key != null && key.isVirtual()) {
            int owned = virtualKeyRepository.getAmount(player.getUniqueId(), keyId);
            if (owned < amount) {
                return false;
            }
            virtualKeyRepository.addAmount(player.getUniqueId(), keyId, -amount);
            return true;
        }

        if (countKeys(player, keyId) < amount) {
            return false;
        }
        int remaining = amount;
        for (ItemStack item : player.getInventory().getContents()) {
            if (remaining <= 0) break;
            if (item == null) continue;
            if (!keyId.equals(getKeyIdFromItem(item))) continue;

            int take = Math.min(item.getAmount(), remaining);
            item.setAmount(item.getAmount() - take);
            remaining -= take;
        }
        return remaining <= 0;
    }

    /**
     * Wydaje graczowi klucze zgodnie z ich rodzajem - fizyczny przedmiot do ekwipunku,
     * lub zwiększenie licznika w bazie dla kluczy wirtualnych.
     */
    /**
     * Daje klucze graczowi online: wirtualne do bazy, fizyczne do ekwipunku.
     *
     * @return ile fizycznych kluczy nie zmieściło się w ekwipunku (0 = wszystkie wydane)
     */
    public int giveKeys(Player player, CrateKey key, int amount) {
        if (key.isVirtual()) {
            virtualKeyRepository.addAmount(player.getUniqueId(), key.getId(), amount);
            return 0;
        }
        int left = 0;
        for (ItemStack rest : player.getInventory().addItem(buildKeyItem(key, amount)).values()) {
            left += rest.getAmount();
        }
        return left;
    }

    /** Dodaje (albo odejmuje) wirtualne klucze graczowi, także offline. */
    public void addVirtualKeys(java.util.UUID playerId, String keyId, int delta) {
        virtualKeyRepository.addAmount(playerId, keyId, delta);
    }

    /** Wirtualne klucze gracza (także offline). */
    public int virtualKeys(java.util.UUID playerId, String keyId) {
        return virtualKeyRepository.getAmount(playerId, keyId);
    }

    public KeysConfig getKeysConfig() {
        return keysConfig;
    }
}
