package pl.dcplugins.crates.service;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import pl.dcplugins.crates.config.KeysConfig;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.storage.VirtualKeyRepository;
import pl.dcplugins.crates.util.ItemBuilder;
import pl.dcplugins.crates.util.Keys;

import java.util.HashMap;
import java.util.Map;

/**
 * Zarządza kluczami - zarówno fizycznymi (zwykłe przedmioty w ekwipunku, oznaczone
 * przez PDC), jak i "wirtualnymi" ({@link CrateKey#isVirtual()}), przechowywanymi jako
 * licznik w bazie danych per gracz. Cała reszta pluginu (CrateOpenService, komendy)
 * korzysta wyłącznie z tej klasy i nie musi wiedzieć, którego rodzaju klucz obsługuje -
 * rozgałęzienie logiki jest w pełni ukryte tutaj.
 */
public class KeyService {

    private final KeysConfig keysConfig;
    private final Keys keys;
    private final VirtualKeyRepository virtualKeyRepository;

    public KeyService(KeysConfig keysConfig, Keys keys, VirtualKeyRepository virtualKeyRepository) {
        this.keysConfig = keysConfig;
        this.keys = keys;
        this.virtualKeyRepository = virtualKeyRepository;
    }

    public ItemStack buildKeyItem(CrateKey key, int amount) {
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("crate", key.getLinkedCrateId() == null ? "-" : key.getLinkedCrateId());

        return new ItemBuilder(key.getMaterial())
                .name(key.getDisplayName())
                .lore(key.getLore())
                .glow(key.isGlow())
                .amount(amount)
                .maxStackSize(key.isStackable() ? null : 1)
                .pdc(keys.keyId, PersistentDataType.STRING, key.getId())
                .build();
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
    public void giveKeys(Player player, CrateKey key, int amount) {
        if (key.isVirtual()) {
            virtualKeyRepository.addAmount(player.getUniqueId(), key.getId(), amount);
        } else {
            player.getInventory().addItem(buildKeyItem(key, amount));
        }
    }

    public KeysConfig getKeysConfig() {
        return keysConfig;
    }
}
