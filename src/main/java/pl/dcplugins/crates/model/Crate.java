package pl.dcplugins.crates.model;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * Definicja typu skrzynki (np. "Pospolita").
 */
public class Crate {

    private final String id;
    private String displayName;
    private Material blockMaterial;
    private String keyId;
    private final List<CrateReward> rewards = new ArrayList<>();
    private List<String> hologramLines = new ArrayList<>();
    private List<String> description = new ArrayList<>();
    private int animationDurationTicks = -1; // -1 = użyj wartości domyślnej z config.yml
    private AnimationType animationType = null; // null = użyj domyślnego trybu z config.yml
    private Boolean rarityWeightsEnabled = null; // null = użyj domyślnego ustawienia z config.yml
    private ItemStack crateItem = null; // null = funkcja "przedmiotu skrzyni" nieużywana dla tej skrzynki
    private boolean crateItemStackable = true;
    private boolean knockbackEnabled = false;
    private boolean permissionRequired = false; // wymaga dodatkowo dccrates.crate.<id>
    private List<String> openCommands = new ArrayList<>(); // wykonywane zawsze po otwarciu, niezależnie od nagrody
    private boolean hologramEnabled = true;
    private boolean openLimitEnabled = false;
    private int openLimitCooldownSeconds = 0;
    private int openLimitAmount = 1; // ile otwarć dozwolonych w oknie cooldownu
    private CooldownRule cooldownGlobal = CooldownRule.NONE;
    private CooldownRule cooldownPlayer = CooldownRule.NONE;
    private String modelId = null; // model ModelEngine na bloku skrzynki; null = bez modelu
    private int modelYaw = 0; // obrót modelu w stopniach (0, 90, 180, 270)
    private String nexoModelId; // przedmiot Nexo jako model na bloku (ItemDisplay)
    private int nexoModelYaw = 0; // obrót modelu Nexo w stopniach
    private String modelIdleAnimation = null; // animacja bezczynności modelu; null = z config.yml
    private String modelOpenAnimation = null; // animacja otwarcia modelu; null = z config.yml
    private Vector hologramOffset = null; // przesunięcie hologramu; null = z config.yml
    private boolean particlesEnabled = false; // efekty: cząsteczki wokół bloku
    private String particle = null; // efekty: typ cząsteczki; null = effects.particles.default-particle
    private ParticleShape particleShape = null; // efekty: kształt; null = effects.particles.default-shape
    private boolean rewardsDisplayEnabled = false; // efekty: krążące nagrody (ItemDisplay) nad blokiem
    private int rewardsDisplayCount = -1; // efekty: ile nagród krąży; -1 = effects.rewards.default-count

    public Crate(String id, String displayName, Material blockMaterial, String keyId) {
        this.id = id;
        this.displayName = displayName;
        this.blockMaterial = blockMaterial;
        this.keyId = keyId;
    }

    public String getId() {
        return id;
    }

    public String getModelId() {
        return modelId;
    }

    public void setModelId(String modelId) {
        this.modelId = modelId == null || modelId.isBlank() ? null : modelId;
    }

    /** ID przedmiotu Nexo pokazywanego jako model na bloku skrzynki albo {@code null}. */
    public String getNexoModelId() {
        return nexoModelId;
    }

    public void setNexoModelId(String nexoModelId) {
        this.nexoModelId = nexoModelId == null || nexoModelId.isBlank() ? null : nexoModelId;
    }

    public int getNexoModelYaw() {
        return nexoModelYaw;
    }

    public void setNexoModelYaw(int nexoModelYaw) {
        this.nexoModelYaw = Math.floorMod(nexoModelYaw, 360);
    }

    public int getModelYaw() {
        return modelYaw;
    }

    public void setModelYaw(int modelYaw) {
        this.modelYaw = Math.floorMod(modelYaw, 360);
    }

    /** Animacja bezczynności tego modelu; null = modelengine.idle-animation z config.yml, "" = brak animacji. */
    public String getModelIdleAnimation() {
        return modelIdleAnimation;
    }

    public void setModelIdleAnimation(String animation) {
        this.modelIdleAnimation = animation == null ? null : animation.trim();
    }

    /** Animacja otwarcia tego modelu; null = modelengine.open-animation z config.yml, "" = brak animacji. */
    public String getModelOpenAnimation() {
        return modelOpenAnimation;
    }

    public void setModelOpenAnimation(String animation) {
        this.modelOpenAnimation = animation == null ? null : animation.trim();
    }

    /** Przesunięcie hologramu od bloku skrzynki; null = hologram.offset z config.yml. */
    public Vector getHologramOffset() {
        return hologramOffset == null ? null : hologramOffset.clone();
    }

    public void setHologramOffset(Vector hologramOffset) {
        this.hologramOffset = hologramOffset == null ? null : hologramOffset.clone();
    }

    public boolean isParticlesEnabled() {
        return particlesEnabled;
    }

    public void setParticlesEnabled(boolean particlesEnabled) {
        this.particlesEnabled = particlesEnabled;
    }

    /** Nazwa cząsteczki (np. END_ROD); null = effects.particles.default-particle z config.yml. */
    public String getParticle() {
        return particle;
    }

    public void setParticle(String particle) {
        this.particle = particle == null || particle.isBlank() ? null : particle;
    }

    /** Kształt cząsteczek; null = effects.particles.default-shape z config.yml. */
    public ParticleShape getParticleShape() {
        return particleShape;
    }

    public void setParticleShape(ParticleShape particleShape) {
        this.particleShape = particleShape;
    }

    public boolean isRewardsDisplayEnabled() {
        return rewardsDisplayEnabled;
    }

    public void setRewardsDisplayEnabled(boolean rewardsDisplayEnabled) {
        this.rewardsDisplayEnabled = rewardsDisplayEnabled;
    }

    /** Ile nagród krąży nad blokiem; -1 = effects.rewards.default-count z config.yml. */
    public int getRewardsDisplayCount() {
        return rewardsDisplayCount;
    }

    public void setRewardsDisplayCount(int rewardsDisplayCount) {
        this.rewardsDisplayCount = rewardsDisplayCount;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Material getBlockMaterial() {
        return blockMaterial;
    }

    public void setBlockMaterial(Material blockMaterial) {
        this.blockMaterial = blockMaterial;
    }

    public String getKeyId() {
        return keyId;
    }

    public void setKeyId(String keyId) {
        this.keyId = keyId;
    }

    public List<CrateReward> getRewards() {
        return rewards;
    }

    public List<String> getHologramLines() {
        return hologramLines;
    }

    public void setHologramLines(List<String> hologramLines) {
        this.hologramLines = hologramLines;
    }

    public List<String> getDescription() {
        return description;
    }

    public void setDescription(List<String> description) {
        this.description = description == null ? new ArrayList<>() : description;
    }

    public int getAnimationDurationTicks() {
        return animationDurationTicks;
    }

    public void setAnimationDurationTicks(int animationDurationTicks) {
        this.animationDurationTicks = animationDurationTicks;
    }

    public AnimationType getAnimationType() {
        return animationType;
    }

    public void setAnimationType(AnimationType animationType) {
        this.animationType = animationType;
    }

    public Boolean getRarityWeightsEnabled() {
        return rarityWeightsEnabled;
    }

    public void setRarityWeightsEnabled(Boolean rarityWeightsEnabled) {
        this.rarityWeightsEnabled = rarityWeightsEnabled;
    }

    public ItemStack getCrateItem() {
        return crateItem;
    }

    public void setCrateItem(ItemStack crateItem) {
        this.crateItem = crateItem;
    }

    public boolean isCrateItemStackable() {
        return crateItemStackable;
    }

    public void setCrateItemStackable(boolean crateItemStackable) {
        this.crateItemStackable = crateItemStackable;
    }

    public boolean isKnockbackEnabled() {
        return knockbackEnabled;
    }

    public void setKnockbackEnabled(boolean knockbackEnabled) {
        this.knockbackEnabled = knockbackEnabled;
    }

    public boolean isPermissionRequired() {
        return permissionRequired;
    }

    public void setPermissionRequired(boolean permissionRequired) {
        this.permissionRequired = permissionRequired;
    }

    /**
     * Zwraca nazwę węzła uprawnień specyficznego dla tej skrzynki (dccrates.crate.&lt;id&gt;),
     * używanego tylko gdy {@link #isPermissionRequired()} zwraca true.
     */
    public String getPermissionNode() {
        return "dccrates.crate." + id;
    }

    public List<String> getOpenCommands() {
        return openCommands;
    }

    public void setOpenCommands(List<String> openCommands) {
        this.openCommands = openCommands == null ? new ArrayList<>() : openCommands;
    }

    public boolean isHologramEnabled() {
        return hologramEnabled;
    }

    public void setHologramEnabled(boolean hologramEnabled) {
        this.hologramEnabled = hologramEnabled;
    }

    public boolean isOpenLimitEnabled() {
        return openLimitEnabled;
    }

    public void setOpenLimitEnabled(boolean openLimitEnabled) {
        this.openLimitEnabled = openLimitEnabled;
    }

    public int getOpenLimitCooldownSeconds() {
        return openLimitCooldownSeconds;
    }

    public void setOpenLimitCooldownSeconds(int openLimitCooldownSeconds) {
        this.openLimitCooldownSeconds = openLimitCooldownSeconds;
    }

    public int getOpenLimitAmount() {
        return openLimitAmount;
    }

    public void setOpenLimitAmount(int openLimitAmount) {
        this.openLimitAmount = Math.max(1, openLimitAmount);
    }

    /** Cooldown otwierania na całym serwerze (po każdym otwarciu przez kogokolwiek), zapisywany w bazie. */
    public CooldownRule getCooldownGlobal() {
        return cooldownGlobal;
    }

    public void setCooldownGlobal(CooldownRule cooldownGlobal) {
        this.cooldownGlobal = cooldownGlobal == null ? CooldownRule.NONE : cooldownGlobal;
    }

    /** Cooldown otwierania dla gracza (po jego otwarciu), zapisywany w bazie. */
    public CooldownRule getCooldownPlayer() {
        return cooldownPlayer;
    }

    public void setCooldownPlayer(CooldownRule cooldownPlayer) {
        this.cooldownPlayer = cooldownPlayer == null ? CooldownRule.NONE : cooldownPlayer;
    }

    /** Nagroda o danym ID albo {@code null}. */
    public CrateReward getReward(String rewardId) {
        if (rewardId == null) return null;
        for (CrateReward reward : rewards) {
            if (reward.getId().equals(rewardId)) return reward;
        }
        return null;
    }
}
