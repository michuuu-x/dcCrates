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
    private double weight;
    private String displayName;
    private String rarityId;
    private RewardType rewardType = RewardType.ITEM;
    private List<String> commands = new ArrayList<>();
    /** Opis nagrody w podglądzie (osobno od lore przedmiotu). */
    private List<String> description = new ArrayList<>();
    /** Ogłoszenie wygranej na czacie wszystkim graczom. */
    private boolean broadcast;
    /** Ile razy nagroda może wypaść na całym serwerze / jednemu graczowi (0 = bez limitu). */
    private int limitGlobal;
    private int limitPlayer;
    /** Cooldown po wygranej: na całym serwerze / dla gracza, który ją wygrał. */
    private CooldownRule cooldownGlobal = CooldownRule.NONE;
    private CooldownRule cooldownPlayer = CooldownRule.NONE;
    /** ID nagrody zastępczej, wydawanej zamiast tej, gdy limit albo cooldown ją blokuje (null = brak). */
    private String alternativeId;

    public CrateReward(String id, ItemStack displayItem, double weight, String displayName) {
        this.id = id;
        this.displayItem = displayItem;
        this.weight = Math.max(0, weight); // waga ujemna = 0 (nagroda nie wypada)
        this.displayName = displayName;
    }

    public static CrateReward create(ItemStack item, double weight, String displayName) {
        return new CrateReward(UUID.randomUUID().toString().substring(0, 8), item, weight, displayName);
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

    public double getWeight() {
        return weight;
    }

    public void setWeight(double weight) {
        this.weight = Math.max(0, weight); // waga ujemna = 0 (nagroda nie wypada)
    }

    /** Nagroda z wagą ≤ 0 nigdy nie wypada (dalej widać ją w podglądzie). */
    public boolean isRollable() {
        return weight > 0;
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

    public List<String> getDescription() {
        return description;
    }

    public void setDescription(List<String> description) {
        this.description = description == null ? new ArrayList<>() : new ArrayList<>(description);
    }

    public boolean isBroadcast() {
        return broadcast;
    }

    public void setBroadcast(boolean broadcast) {
        this.broadcast = broadcast;
    }

    public int getLimitGlobal() {
        return limitGlobal;
    }

    public void setLimitGlobal(int limitGlobal) {
        this.limitGlobal = Math.max(0, limitGlobal);
    }

    public int getLimitPlayer() {
        return limitPlayer;
    }

    public void setLimitPlayer(int limitPlayer) {
        this.limitPlayer = Math.max(0, limitPlayer);
    }

    public CooldownRule getCooldownGlobal() {
        return cooldownGlobal;
    }

    public void setCooldownGlobal(CooldownRule cooldownGlobal) {
        this.cooldownGlobal = cooldownGlobal == null ? CooldownRule.NONE : cooldownGlobal;
    }

    public CooldownRule getCooldownPlayer() {
        return cooldownPlayer;
    }

    public void setCooldownPlayer(CooldownRule cooldownPlayer) {
        this.cooldownPlayer = cooldownPlayer == null ? CooldownRule.NONE : cooldownPlayer;
    }

    public String getAlternativeId() {
        return alternativeId;
    }

    public void setAlternativeId(String alternativeId) {
        this.alternativeId = alternativeId == null || alternativeId.isBlank() ? null : alternativeId;
    }

    /** Czy nagroda ma limit albo cooldown - tylko takie wygrane trafiają do bazy. */
    public boolean isTracked() {
        return limitGlobal > 0 || limitPlayer > 0 || cooldownGlobal.isActive() || cooldownPlayer.isActive();
    }
}

