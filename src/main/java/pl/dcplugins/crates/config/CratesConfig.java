package pl.dcplugins.crates.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;

import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Przechowuje definicje skrzynek (typy, nagrody, hologramy) w pliku crates.yml.
 * Plik jest edytowalny zarówno ręcznie, jak i przez GUI edytora w grze.
 */
public class CratesConfig {

    private static final int CURRENT_VERSION = 1;

    private final JavaPlugin plugin;
    private final File file;
    private FileConfiguration config;
    private final Map<String, Crate> crates = new LinkedHashMap<>();

    public CratesConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "crates.yml");
    }

    public void load() {
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Nie udało się utworzyć crates.yml: " + e.getMessage());
            }
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        migrate();
        crates.clear();

        ConfigurationSection section = config.getConfigurationSection("crates");
        if (section == null) {
            return;
        }
        for (String id : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(id);
            if (s == null) continue;

            Material blockMaterial = Material.matchMaterial(s.getString("block-material", "CHEST"));
            if (blockMaterial == null) blockMaterial = Material.CHEST;

            Crate crate = new Crate(id, s.getString("display-name", id), blockMaterial, s.getString("key-id"));
            crate.setAnimationDurationTicks(s.getInt("animation-duration-ticks", -1));
            crate.setAnimationType(pl.dcplugins.crates.model.AnimationType.fromString(s.getString("animation-type", null)));
            crate.setRarityWeightsEnabled(s.isSet("rarity-weights-enabled") ? s.getBoolean("rarity-weights-enabled") : null);
            crate.setHologramLines(s.getStringList("hologram-lines"));
            crate.setDescription(s.getStringList("description"));
            crate.setCrateItem(s.getItemStack("crate-item"));
            crate.setCrateItemStackable(s.getBoolean("crate-item-stackable", true));
            crate.setKnockbackEnabled(s.getBoolean("knockback-enabled", false));
            crate.setPermissionRequired(s.getBoolean("permission-required", false));
            crate.setOpenCommands(s.getStringList("open-commands"));
            crate.setHologramEnabled(s.getBoolean("hologram-enabled", true));
            crate.setOpenLimitEnabled(s.getBoolean("open-limit-enabled", false));
            crate.setOpenLimitCooldownSeconds(s.getInt("open-limit-cooldown-seconds", 0));
            crate.setOpenLimitAmount(s.getInt("open-limit-amount", 1));
            crate.setModelId(s.getString("model-id"));
            crate.setModelYaw(s.getInt("model-yaw", 0));
            crate.setModelIdleAnimation(s.getString("model-idle-animation"));
            crate.setModelOpenAnimation(s.getString("model-open-animation"));
            ConfigurationSection effects = s.getConfigurationSection("effects");
            if (effects != null) {
                crate.setParticlesEnabled(effects.getBoolean("particles", false));
                crate.setParticle(effects.getString("particle"));
                crate.setParticleShape(pl.dcplugins.crates.model.ParticleShape.fromString(effects.getString("shape")));
                crate.setRewardsDisplayEnabled(effects.getBoolean("rewards", false));
                crate.setRewardsDisplayCount(effects.getInt("rewards-count", -1));
            }
            ConfigurationSection offset = s.getConfigurationSection("hologram-offset");
            if (offset != null) {
                crate.setHologramOffset(new org.bukkit.util.Vector(
                        offset.getDouble("x"), offset.getDouble("y"), offset.getDouble("z")));
            }

            ConfigurationSection rewardsSection = s.getConfigurationSection("rewards");
            if (rewardsSection != null) {
                for (String rewardId : rewardsSection.getKeys(false)) {
                    ConfigurationSection r = rewardsSection.getConfigurationSection(rewardId);
                    if (r == null) continue;
                    ItemStack item = r.getItemStack("item");
                    double chance = r.getDouble("chance", 1.0);
                    String displayName = r.getString("display-name", rewardId);
                    if (item != null) {
                        CrateReward reward = new CrateReward(rewardId, item, chance, displayName);
                        reward.setRarityId(r.getString("rarity-id"));
                        reward.setRewardType(pl.dcplugins.crates.model.RewardType.fromString(r.getString("reward-type")));
                        reward.setCommands(r.getStringList("commands"));
                        crate.getRewards().add(reward);
                    }
                }
            }
            crates.put(id, crate);
        }
    }

    public void reload() {
        load();
    }

    private void migrate() {
        int version = config.getInt("version", 0);
        if (version < CURRENT_VERSION) {
            config.set("version", CURRENT_VERSION);
        }
    }

    public void save() {
        config.set("version", CURRENT_VERSION);
        for (Crate crate : crates.values()) {
            String path = "crates." + crate.getId();
            config.set(path + ".display-name", crate.getDisplayName());
            config.set(path + ".block-material", crate.getBlockMaterial().name());
            config.set(path + ".key-id", crate.getKeyId());
            config.set(path + ".animation-duration-ticks", crate.getAnimationDurationTicks());
            config.set(path + ".animation-type", crate.getAnimationType() == null ? null : crate.getAnimationType().name());
            config.set(path + ".rarity-weights-enabled", crate.getRarityWeightsEnabled());
            config.set(path + ".hologram-lines", crate.getHologramLines());
            config.set(path + ".description", crate.getDescription());
            config.set(path + ".crate-item", crate.getCrateItem());
            config.set(path + ".crate-item-stackable", crate.isCrateItemStackable());
            config.set(path + ".knockback-enabled", crate.isKnockbackEnabled());
            config.set(path + ".permission-required", crate.isPermissionRequired());
            config.set(path + ".open-commands", crate.getOpenCommands());
            config.set(path + ".hologram-enabled", crate.isHologramEnabled());
            config.set(path + ".open-limit-enabled", crate.isOpenLimitEnabled());
            config.set(path + ".open-limit-cooldown-seconds", crate.getOpenLimitCooldownSeconds());
            config.set(path + ".open-limit-amount", crate.getOpenLimitAmount());
            config.set(path + ".model-id", crate.getModelId());
            config.set(path + ".model-yaw", crate.getModelYaw());
            config.set(path + ".model-idle-animation", crate.getModelIdleAnimation());
            config.set(path + ".model-open-animation", crate.getModelOpenAnimation());
            config.set(path + ".effects.particles", crate.isParticlesEnabled());
            config.set(path + ".effects.particle", crate.getParticle());
            config.set(path + ".effects.shape", crate.getParticleShape() == null ? null : crate.getParticleShape().name());
            config.set(path + ".effects.rewards", crate.isRewardsDisplayEnabled());
            config.set(path + ".effects.rewards-count", crate.getRewardsDisplayCount());
            org.bukkit.util.Vector offset = crate.getHologramOffset();
            config.set(path + ".hologram-offset", null);
            if (offset != null) {
                config.set(path + ".hologram-offset.x", offset.getX());
                config.set(path + ".hologram-offset.y", offset.getY());
                config.set(path + ".hologram-offset.z", offset.getZ());
            }

            config.set(path + ".rewards", null);
            for (CrateReward reward : crate.getRewards()) {
                String rewardPath = path + ".rewards." + reward.getId();
                config.set(rewardPath + ".item", reward.getDisplayItem());
                config.set(rewardPath + ".chance", reward.getChance());
                config.set(rewardPath + ".display-name", reward.getDisplayName());
                config.set(rewardPath + ".rarity-id", reward.getRarityId());
                config.set(rewardPath + ".reward-type", reward.getRewardType().name());
                config.set(rewardPath + ".commands", reward.getCommands());
            }
        }
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udało się zapisać crates.yml: " + e.getMessage());
        }
    }

    public Map<String, Crate> getCrates() {
        return crates;
    }

    public Crate get(String id) {
        return crates.get(id);
    }

    public void put(Crate crate) {
        crates.put(crate.getId(), crate);
    }

    public void remove(String id) {
        crates.remove(id);
        config.set("crates." + id, null);
    }
}
