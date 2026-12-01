package pl.dcplugins.crates.service;

import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.Rarity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class RewardService {

    private final Random random = new Random();

    public CrateReward roll(List<CrateReward> rewards) {
        if (rewards.isEmpty()) {
            return null;
        }
        double totalWeight = rewards.stream().mapToDouble(CrateReward::getChance).sum();
        if (totalWeight <= 0) {
            return rewards.get(random.nextInt(rewards.size()));
        }
        double roll = random.nextDouble() * totalWeight;
        double cumulative = 0;
        for (CrateReward reward : rewards) {
            cumulative += reward.getChance();
            if (roll <= cumulative) {
                return reward;
            }
        }
        return rewards.get(rewards.size() - 1);
    }

    /**
     * Losowanie dwuetapowe ("Rarity Weights"): najpierw wybierana jest rzadkość
     * proporcjonalnie do jej wagi (spośród rzadkości faktycznie reprezentowanych
     * w puli), a dopiero potem konkretna nagroda w obrębie tej rzadkości (wg jej
     * indywidualnej szansy). Nagrody bez przypisanej rzadkości tworzą własną,
     * neutralną "grupę" o wadze 1.0.
     */
    public CrateReward rollWithRarityWeights(List<CrateReward> rewards, RaritiesConfig raritiesConfig) {
        if (rewards.isEmpty()) {
            return null;
        }

        Map<String, List<CrateReward>> byRarity = new LinkedHashMap<>();
        for (CrateReward reward : rewards) {
            String key = reward.getRarityId() == null ? "" : reward.getRarityId();
            byRarity.computeIfAbsent(key, k -> new ArrayList<>()).add(reward);
        }

        Map<String, Double> weights = new LinkedHashMap<>();
        double totalWeight = 0;
        for (String rarityId : byRarity.keySet()) {
            Rarity rarity = rarityId.isEmpty() ? null : raritiesConfig.get(rarityId);
            double weight = rarity != null ? rarity.getWeight() : 1.0;
            if (weight <= 0) {
                weight = 1.0;
            }
            weights.put(rarityId, weight);
            totalWeight += weight;
        }

        double roll = random.nextDouble() * totalWeight;
        double cumulative = 0;
        String selectedRarityId = null;
        for (Map.Entry<String, Double> entry : weights.entrySet()) {
            cumulative += entry.getValue();
            if (roll <= cumulative) {
                selectedRarityId = entry.getKey();
                break;
            }
        }
        if (selectedRarityId == null) {
            selectedRarityId = byRarity.keySet().iterator().next();
        }

        return roll(byRarity.get(selectedRarityId));
    }

    public CrateReward randomForAnimation(List<CrateReward> rewards) {
        if (rewards.isEmpty()) {
            return null;
        }
        return rewards.get(random.nextInt(rewards.size()));
    }
}
