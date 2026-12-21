package pl.dcplugins.crates.service;

import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import org.bukkit.entity.Player;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.Rarity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.ToDoubleFunction;

/**
 * System wag nagród (jak w ExcellentCrates): każda nagroda ma wagę, a szansa na jej wylosowanie
 * to {@code waga / suma wag wszystkich nagród skrzynki}. Wagi nie muszą sumować się do 100 -
 * nagroda z wagą 10 wypada dwa razy częściej niż nagroda z wagą 5. Nagroda z wagą 0 (lub ujemną)
 * nigdy nie wypada, ale dalej jest widoczna w podglądzie.
 * <p>
 * Przy włączonym "Rarity Weights" losowanie jest dwuetapowe: najpierw rzadkość (wg wagi
 * z rarities.yml), potem nagroda w jej obrębie (wg wagi nagrody).
 */
public class RewardService {

    /** Waga grupy nagród bez rzadkości (lub z rzadkością o wadze ≤ 0) przy "Rarity Weights". */
    private static final double NEUTRAL_RARITY_WEIGHT = 1.0;
    private static final double PERCENT = 100.0;

    private final ConfigManager configManager;
    private final RaritiesConfig raritiesConfig;
    private final RewardLimitService limits;

    public RewardService(ConfigManager configManager, RaritiesConfig raritiesConfig, RewardLimitService limits) {
        this.limits = limits;
        this.configManager = configManager;
        this.raritiesConfig = raritiesConfig;
    }

    /** Czy skrzynka losuje dwuetapowo (rzadkość, potem nagroda) - ustawienie skrzynki albo z config.yml. */
    public boolean usesRarityWeights(Crate crate) {
        Boolean override = crate.getRarityWeightsEnabled();
        return override != null ? override : configManager.isRarityWeightsEnabledByDefault();
    }

    /** Nagrody, które mogą wypaść (waga > 0). */
    public List<CrateReward> rollable(Collection<CrateReward> rewards) {
        return rewards.stream().filter(CrateReward::isRollable).toList();
    }

    /** Losuje nagrodę dla skrzynki bez gracza (tylko blokady globalne). */
    public CrateReward roll(Crate crate) {
        return roll(crate, null);
    }

    /**
     * Losuje nagrodę dla gracza albo {@code null}, gdy nic nie może wypaść. Nagroda zablokowana limitem lub
     * cooldownem nie wypada; jeśli ma dostępną nagrodę zastępczą, zostaje w losowaniu i wypada zamiast niej zastępcza.
     */
    public CrateReward roll(Crate crate, Player player) {
        List<CrateReward> pool = pool(crate, player);
        if (pool.isEmpty()) {
            return null;
        }
        CrateReward picked;
        if (!usesRarityWeights(crate)) {
            picked = select(pool, CrateReward::getWeight);
        } else {
            Map<String, List<CrateReward>> groups = groupByRarity(pool);
            String rarityId = select(groups.keySet(), this::rarityWeight);
            picked = select(groups.get(rarityId), CrateReward::getWeight);
        }
        return limits.isAvailable(player, crate, picked) ? picked : alternative(crate, player, picked);
    }

    /** Czy coś może teraz wypaść graczowi z tej skrzynki. */
    public boolean hasRollable(Crate crate, Player player) {
        return !pool(crate, player).isEmpty();
    }

    /** Nagrody, które mogą wypaść graczowi: dostępne albo z dostępną nagrodą zastępczą. */
    private List<CrateReward> pool(Crate crate, Player player) {
        return rollable(crate.getRewards()).stream()
                .filter(reward -> limits.isAvailable(player, crate, reward) || alternative(crate, player, reward) != null)
                .toList();
    }

    /** Dostępna nagroda zastępcza (bez łańcuchów) albo {@code null}. */
    private CrateReward alternative(Crate crate, Player player, CrateReward reward) {
        CrateReward alternative = crate.getReward(reward.getAlternativeId());
        if (alternative == null || alternative == reward) return null;
        return limits.isAvailable(player, crate, alternative) ? alternative : null;
    }

    /** Suma wag nagród, które mogą wypaść. */
    public double totalWeight(Crate crate) {
        return sum(rollable(crate.getRewards()), CrateReward::getWeight);
    }

    /** Realna szansa (0-100%) na wylosowanie nagrody z tej skrzynki, z uwzględnieniem trybu losowania. */
    public double chancePercent(Crate crate, CrateReward reward) {
        if (!reward.isRollable()) {
            return 0;
        }
        List<CrateReward> pool = rollable(crate.getRewards());
        if (!usesRarityWeights(crate)) {
            double total = sum(pool, CrateReward::getWeight);
            return total <= 0 ? 0 : reward.getWeight() / total * PERCENT;
        }
        Map<String, List<CrateReward>> groups = groupByRarity(pool);
        List<CrateReward> group = groups.get(rarityKey(reward));
        if (group == null) {
            return 0;
        }
        double rarityTotal = sum(groups.keySet(), this::rarityWeight);
        double groupTotal = sum(group, CrateReward::getWeight);
        return rarityWeight(rarityKey(reward)) / rarityTotal * reward.getWeight() / groupTotal * PERCENT;
    }

    /** Losowa nagroda do "kręcących się" slotów animacji (bez wag, tylko z tych, które mogą wypaść). */
    public CrateReward randomForAnimation(List<CrateReward> rewards) {
        List<CrateReward> pool = rollable(rewards);
        if (pool.isEmpty()) {
            pool = rewards;
        }
        if (pool.isEmpty()) {
            return null;
        }
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    /** Losowanie ważone: element wypada z prawdopodobieństwem waga / suma wag. */
    private static <T> T select(Collection<T> items, ToDoubleFunction<T> weight) {
        double total = sum(items, weight);
        double roll = ThreadLocalRandom.current().nextDouble(total);
        double cumulative = 0;
        T last = null;
        for (T item : items) {
            cumulative += weight.applyAsDouble(item);
            last = item;
            if (roll < cumulative) {
                return item;
            }
        }
        // Zaokrąglenia na samej granicy przedziału
        return last;
    }

    private static <T> double sum(Collection<T> items, ToDoubleFunction<T> weight) {
        double total = 0;
        for (T item : items) {
            total += weight.applyAsDouble(item);
        }
        return total;
    }

    private static Map<String, List<CrateReward>> groupByRarity(List<CrateReward> rewards) {
        Map<String, List<CrateReward>> groups = new LinkedHashMap<>();
        for (CrateReward reward : rewards) {
            groups.computeIfAbsent(rarityKey(reward), k -> new ArrayList<>()).add(reward);
        }
        return groups;
    }

    private static String rarityKey(CrateReward reward) {
        return reward.getRarityId() == null ? "" : reward.getRarityId();
    }

    private double rarityWeight(String rarityId) {
        Rarity rarity = rarityId.isEmpty() ? null : raritiesConfig.get(rarityId);
        double weight = rarity != null ? rarity.getWeight() : NEUTRAL_RARITY_WEIGHT;
        return weight > 0 ? weight : NEUTRAL_RARITY_WEIGHT;
    }
}
