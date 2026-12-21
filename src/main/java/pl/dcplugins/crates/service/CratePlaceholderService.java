package pl.dcplugins.crates.service;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import pl.dcplugins.crates.config.KeysConfig;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.model.CrateReward;

import java.util.Locale;

/**
 * Wartości placeholderów {@code %dccrates_<nazwa>%} - wspólne dla rozszerzenia PlaceholderAPI i dla
 * podstawiania wewnętrznego (działa też bez PlaceholderAPI). Nagrodę podaje się jako {@code <skrzynka>;<nagroda>}.
 * <ul>
 *     <li>{@code keys_<klucz>} - klucze gracza (wirtualne albo w ekwipunku)</li>
 *     <li>{@code unclaimed_<klucz>} - nieodebrane klucze gracza</li>
 *     <li>{@code crate_cooldown_<skrzynka>}, {@code crate_global_cooldown_<skrzynka>} - pozostały cooldown skrzynki</li>
 *     <li>{@code crate_total_weight_<skrzynka>}, {@code crate_rewards_<skrzynka>} - suma wag i liczba nagród</li>
 *     <li>{@code reward_chance_}, {@code reward_weight_}, {@code reward_limit_global_}, {@code reward_limit_player_},
 *     {@code reward_cooldown_} + {@code <skrzynka>;<nagroda>}</li>
 * </ul>
 */
public class CratePlaceholderService {

    private static final char REWARD_SEPARATOR = ';';

    private final CrateService crateService;
    private final KeysConfig keysConfig;
    private final KeyService keyService;
    private final KeyDeliveryService keyDelivery;
    private final RewardService rewardService;
    private final RewardLimitService rewardLimits;
    private final CrateCooldownService crateCooldowns;
    private final CooldownService cooldowns;
    private final NumberFormatter numbers;

    public CratePlaceholderService(CrateService crateService, KeysConfig keysConfig, KeyService keyService,
                                   KeyDeliveryService keyDelivery, RewardService rewardService,
                                   RewardLimitService rewardLimits, CrateCooldownService crateCooldowns,
                                   CooldownService cooldowns, NumberFormatter numbers) {
        this.crateService = crateService;
        this.keysConfig = keysConfig;
        this.keyService = keyService;
        this.keyDelivery = keyDelivery;
        this.rewardService = rewardService;
        this.rewardLimits = rewardLimits;
        this.crateCooldowns = crateCooldowns;
        this.cooldowns = cooldowns;
        this.numbers = numbers;
    }

    /** Wartość placeholdera (bez {@code dccrates_} i znaków %) albo null, gdy nieznany. {@code player} może być null. */
    public String resolve(OfflinePlayer player, String params) {
        String key = params.toLowerCase(Locale.ROOT);
        if (key.startsWith("keys_")) return keys(player, key.substring(5));
        if (key.startsWith("unclaimed_")) {
            return player == null ? null : numbers.format(keyDelivery.unclaimed(player.getUniqueId(), key.substring(10)));
        }
        if (key.startsWith("crate_global_cooldown_")) {
            Crate crate = crateService.get(key.substring(22));
            return crate == null ? null : cooldowns.format(crateCooldowns.globalSeconds(crate));
        }
        if (key.startsWith("crate_cooldown_")) {
            Crate crate = crateService.get(key.substring(15));
            return crate == null || player == null ? null : cooldowns.format(crateCooldowns.playerSeconds(player, crate));
        }
        if (key.startsWith("crate_total_weight_")) {
            Crate crate = crateService.get(key.substring(19));
            return crate == null ? null : numbers.format(rewardService.totalWeight(crate));
        }
        if (key.startsWith("crate_rewards_")) {
            Crate crate = crateService.get(key.substring(14));
            return crate == null ? null : numbers.format(crate.getRewards().size());
        }
        if (key.startsWith("reward_")) return reward(player, params.substring(7));
        return null;
    }

    private String keys(OfflinePlayer player, String keyId) {
        CrateKey key = keysConfig.get(keyId);
        if (key == null || player == null) return null;
        if (key.isVirtual()) return numbers.format(keyService.virtualKeys(player.getUniqueId(), keyId));
        Player online = player.getPlayer();
        return numbers.format(online == null ? 0 : keyService.countKeys(online, keyId));
    }

    private String reward(OfflinePlayer player, String params) {
        int split = params.indexOf('_');
        if (split < 0) return null;
        // "limit_global_..." / "limit_player_..." mają dwa człony nazwy
        String type = params.substring(0, split).toLowerCase(Locale.ROOT);
        String rest = params.substring(split + 1);
        if (type.equals("limit")) {
            int second = rest.indexOf('_');
            if (second < 0) return null;
            type = "limit_" + rest.substring(0, second).toLowerCase(Locale.ROOT);
            rest = rest.substring(second + 1);
        }
        int separator = rest.indexOf(REWARD_SEPARATOR);
        if (separator < 0) return null;
        Crate crate = crateService.get(rest.substring(0, separator).toLowerCase(Locale.ROOT));
        if (crate == null) return null;
        CrateReward reward = crate.getReward(rest.substring(separator + 1));
        if (reward == null) return null;
        return switch (type) {
            case "chance" -> numbers.format(rewardService.chancePercent(crate, reward));
            case "weight" -> numbers.format(reward.getWeight());
            case "limit_global" -> remaining(rewardLimits.globalRemaining(crate, reward));
            case "limit_player" -> player == null ? null : remaining(rewardLimits.playerRemaining(player, crate, reward));
            case "cooldown" -> player == null ? null : cooldowns.format(rewardLimits.cooldownSeconds(player, crate, reward));
            default -> null;
        };
    }

    /** Pozostałe wygrane; bez limitu - "-1" (do porównań w innych pluginach). */
    private String remaining(int value) {
        return value == RewardLimitService.UNLIMITED ? String.valueOf(value) : numbers.format(value);
    }
}
