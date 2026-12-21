package pl.dcplugins.crates.service;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import pl.dcplugins.crates.config.KeysConfig;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.model.UnclaimedKeyRepository;

import java.util.Map;
import java.util.UUID;

/**
 * Wydawanie i zabieranie kluczy z obsługą nieodebranych kluczy: fizyczne klucze, które nie zmieściły się
 * w ekwipunku, oraz klucze dla graczy offline trafiają do bazy i czekają na {@code /crates key redeem}
 * (albo na wejście gracza, {@code keys.auto-redeem-on-join}). Wirtualne klucze trafiają do bazy od razu.
 */
public class KeyDeliveryService {

    /** Wynik wydania: ile kluczy gracz dostał od razu, a ile czeka jako nieodebrane. */
    public record Delivery(int given, int stored) {
    }

    private final KeyService keyService;
    private final KeysConfig keysConfig;
    private final UnclaimedKeyRepository unclaimed;

    public KeyDeliveryService(KeyService keyService, KeysConfig keysConfig, UnclaimedKeyRepository unclaimed) {
        this.keyService = keyService;
        this.keysConfig = keysConfig;
        this.unclaimed = unclaimed;
    }

    /** Daje klucze graczowi (online albo offline). */
    public Delivery deliver(OfflinePlayer target, CrateKey key, int amount) {
        if (amount <= 0) return new Delivery(0, 0);
        if (key.isVirtual()) {
            keyService.addVirtualKeys(target.getUniqueId(), key.getId(), amount);
            return new Delivery(amount, 0);
        }
        Player online = target.getPlayer();
        int left = online != null ? keyService.giveKeys(online, key, amount) : amount;
        if (left > 0) {
            unclaimed.addAmount(target.getUniqueId(), key.getId(), left);
        }
        return new Delivery(amount - left, left);
    }

    /**
     * Zabiera do {@code amount} kluczy: wirtualne także offline, fizyczne tylko graczowi online
     * (najpierw z ekwipunku, potem z nieodebranych).
     *
     * @return ile kluczy faktycznie zabrano
     */
    public int take(OfflinePlayer target, CrateKey key, int amount) {
        if (amount <= 0) return 0;
        UUID id = target.getUniqueId();
        if (key.isVirtual()) {
            int taken = Math.min(amount, keyService.virtualKeys(id, key.getId()));
            keyService.addVirtualKeys(id, key.getId(), -taken);
            return taken;
        }
        int taken = 0;
        Player online = target.getPlayer();
        if (online != null) {
            taken = Math.min(amount, keyService.countKeys(online, key.getId()));
            if (taken > 0 && !keyService.removeKeys(online, key.getId(), taken)) taken = 0;
        }
        int fromUnclaimed = Math.min(amount - taken, unclaimed.getAmount(id, key.getId()));
        if (fromUnclaimed > 0) {
            unclaimed.addAmount(id, key.getId(), -fromUnclaimed);
        }
        return taken + fromUnclaimed;
    }

    /** Wszystkie nieodebrane klucze gracza (ID klucza -> ilość). */
    public Map<String, Integer> unclaimed(UUID playerId) {
        return unclaimed.getAll(playerId);
    }

    /** Nieodebrane klucze danego typu. */
    public int unclaimed(UUID playerId, String keyId) {
        return unclaimed.getAmount(playerId, keyId);
    }

    /**
     * Wydaje graczowi nieodebrane klucze, ile się zmieści; reszta czeka dalej. Klucze usunięte z keys.yml
     * są pomijane.
     *
     * @return ile kluczy wydano
     */
    public int redeem(Player player) {
        int given = 0;
        for (Map.Entry<String, Integer> entry : unclaimed.getAll(player.getUniqueId()).entrySet()) {
            CrateKey key = keysConfig.get(entry.getKey());
            if (key == null) continue;
            int amount = entry.getValue();
            int left = key.isVirtual() ? 0 : keyService.giveKeys(player, key, amount);
            if (key.isVirtual()) {
                keyService.addVirtualKeys(player.getUniqueId(), key.getId(), amount);
            }
            unclaimed.setAmount(player.getUniqueId(), key.getId(), left);
            given += amount - left;
        }
        return given;
    }
}
