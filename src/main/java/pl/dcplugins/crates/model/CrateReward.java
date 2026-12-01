package pl.dcplugins.crates.model;

import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Pojedyncza nagroda w puli danej skrzynki. Typ nagrody (ITEM/COMMAND) decyduje o tym,
 * co faktycznie otrzymuje gracz - displayItem służy zawsze jako ikona prezentowana
 * w GUI/animacjach, niezależnie od typu.
 */
public class CrateReward {

    private final String id;
    private ItemStack displayItem;
    private double chance;
    private String displayName;
    private String rarityId;
    private RewardType rewardType = RewardType.ITEM;
    private List<String> commands = new ArrayList<>();

    public CrateReward(String id, ItemStack displayItem, double chance, String displayName) {
        this.id = id;
        this.displayItem = displayItem;
        this.chance = chance;
        this.displayName = displayName;
    }

    public static CrateReward create(ItemStack item, double chance, String displayName) {
        return new CrateReward(UUID.randomUUID().toString().substring(0, 8), item, chance, displayName);
    }

    public String getId() {
        return id;
    }

    public ItemStack getDisplayItem() {
        return displayItem;
    }

    public void setDisplayItem(ItemStack displayItem) {
        this.displayItem = displayItem;
    }

    public double getChance() {
        return chance;
    }

    public void setChance(double chance) {
        this.chance = chance;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getRarityId() {
        return rarityId;
    }

    public void setRarityId(String rarityId) {
        this.rarityId = rarityId;
    }

    public RewardType getRewardType() {
        return rewardType;
    }

    public void setRewardType(RewardType rewardType) {
        this.rewardType = rewardType == null ? RewardType.ITEM : rewardType;
    }

    public List<String> getCommands() {
        return commands;
    }

    public void setCommands(List<String> commands) {
        this.commands = commands == null ? new ArrayList<>() : commands;
    }
}

