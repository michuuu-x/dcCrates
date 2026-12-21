package pl.dcplugins.crates.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import pl.dcplugins.crates.model.AnimationType;
import pl.dcplugins.crates.model.CooldownRule;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.ParticleShape;
import pl.dcplugins.crates.model.RewardType;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Definicje skrzynek (typy, nagrody, hologramy): każda skrzynka w osobnym pliku {@code crates/<id>.yml}
 * (nazwa pliku = ID skrzynki). Pliki są edytowalne ręcznie i przez GUI edytora w grze. Stary wspólny
 * {@code crates.yml} jest przy starcie rozdzielany na osobne pliki i zostaje jako {@code crates.yml.old}.
 */
public class CratesConfig {

    private static final int CURRENT_VERSION = 1;
    private static final String FOLDER = "crates";
    private static final String EXTENSION = ".yml";
    private static final String LEGACY_FILE = "crates.yml";
    private static final String LEGACY_BACKUP_SUFFIX = ".old";
    /** Waga nagrody, która nie ma jej w pliku. */
    private static final double DEFAULT_REWARD_WEIGHT = 1.0;

    private final JavaPlugin plugin;
    private final File folder;
    private final Map<String, Crate> crates = new LinkedHashMap<>();

    public CratesConfig(JavaPlugin plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), FOLDER);
    }

    public void load() {
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("Nie udało się utworzyć folderu " + FOLDER + "/");
        }
        migrateLegacyFile();
        crates.clear();

        File[] files = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(EXTENSION));
        if (files == null) return;
        Arrays.sort(files);
        for (File file : files) {
            String id = file.getName().substring(0, file.getName().length() - EXTENSION.length());
            if (id.isBlank()) continue;
            crates.put(id, read(id, YamlConfiguration.loadConfiguration(file)));
        }
    }

    public void reload() {
        load();
    }

    /** Zapisuje wszystkie skrzynki, każdą do jej pliku. */
    public void save() {
        for (Crate crate : crates.values()) {
            save(crate);
        }
    }

    private void save(Crate crate) {
        YamlConfiguration config = new YamlConfiguration();
        config.set("version", CURRENT_VERSION);
        write(config, crate);
        File file = file(crate.getId());
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udało się zapisać " + FOLDER + "/" + file.getName() + ": " + e.getMessage());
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
        File file = file(id);
        if (file.exists() && !file.delete()) {
            plugin.getLogger().warning("Nie udało się usunąć " + FOLDER + "/" + file.getName());
        }
    }

    private File file(String id) {
        return new File(folder, id + EXTENSION);
    }

    /**
     * Stary {@code crates.yml} (sekcja {@code crates.<id>}): każda skrzynka trafia do własnego pliku
     * (istniejące pliki nie są nadpisywane), a stary plik zostaje jako kopia {@code crates.yml.old}.
     */
    private void migrateLegacyFile() {
        File legacy = new File(plugin.getDataFolder(), LEGACY_FILE);
        if (!legacy.exists()) return;
        ConfigurationSection section = YamlConfiguration.loadConfiguration(legacy).getConfigurationSection("crates");
        int moved = 0;
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection crateSection = section.getConfigurationSection(id);
                if (crateSection == null || file(id).exists()) continue;
                save(read(id, crateSection));
                moved++;
            }
        }
        File backup = new File(plugin.getDataFolder(), LEGACY_FILE + LEGACY_BACKUP_SUFFIX);
        if ((backup.exists() && !backup.delete()) || !legacy.renameTo(backup)) {
            plugin.getLogger().warning("Nie udało się zmienić nazwy " + LEGACY_FILE + " na " + backup.getName());
            return;
        }
        plugin.getLogger().info("Przeniesiono " + moved + " skrzynek z " + LEGACY_FILE + " do folderu " + FOLDER
                + "/ (stary plik: " + backup.getName() + ")");
    }

    private static Crate read(String id, ConfigurationSection s) {
        Material blockMaterial = Material.matchMaterial(s.getString("block-material", "CHEST"));
        if (blockMaterial == null) blockMaterial = Material.CHEST;

        Crate crate = new Crate(id, s.getString("display-name", id), blockMaterial, s.getString("key-id"));
        crate.setAnimationDurationTicks(s.getInt("animation-duration-ticks", -1));
        crate.setAnimationType(AnimationType.fromString(s.getString("animation-type", null)));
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
        crate.setCooldownGlobal(CooldownRule.parse(s.getString("cooldown-global")));
        crate.setCooldownPlayer(CooldownRule.parse(s.getString("cooldown-player")));
        crate.setModelId(s.getString("model-id"));
        crate.setModelYaw(s.getInt("model-yaw", 0));
        crate.setModelIdleAnimation(s.getString("model-idle-animation"));
        crate.setModelOpenAnimation(s.getString("model-open-animation"));
        crate.setNexoModelId(s.getString("nexo-model-id"));
        crate.setNexoModelYaw(s.getInt("nexo-model-yaw", 0));
        ConfigurationSection effects = s.getConfigurationSection("effects");
        if (effects != null) {
            crate.setParticlesEnabled(effects.getBoolean("particles", false));
            crate.setParticle(effects.getString("particle"));
            crate.setParticleShape(ParticleShape.fromString(effects.getString("shape")));
            crate.setRewardsDisplayEnabled(effects.getBoolean("rewards", false));
            crate.setRewardsDisplayCount(effects.getInt("rewards-count", -1));
        }
        ConfigurationSection offset = s.getConfigurationSection("hologram-offset");
        if (offset != null) {
            crate.setHologramOffset(new Vector(offset.getDouble("x"), offset.getDouble("y"), offset.getDouble("z")));
        }

        ConfigurationSection rewardsSection = s.getConfigurationSection("rewards");
        if (rewardsSection != null) {
            for (String rewardId : rewardsSection.getKeys(false)) {
                ConfigurationSection r = rewardsSection.getConfigurationSection(rewardId);
                if (r == null) continue;
                ItemStack item = r.getItemStack("item");
                if (item == null) continue;
                // "chance" to stara nazwa wagi (przed systemem wag) - przy zapisie zamieniana na "weight"
                double weight = r.isSet("weight") ? r.getDouble("weight") : r.getDouble("chance", DEFAULT_REWARD_WEIGHT);
                CrateReward reward = new CrateReward(rewardId, item, weight,
                        r.getString("display-name", rewardId));
                reward.setRarityId(r.getString("rarity-id"));
                reward.setRewardType(RewardType.fromString(r.getString("reward-type")));
                reward.setCommands(r.getStringList("commands"));
                reward.setDescription(r.getStringList("description"));
                reward.setBroadcast(r.getBoolean("broadcast", false));
                reward.setLimitGlobal(r.getInt("limit-global", 0));
                reward.setLimitPlayer(r.getInt("limit-player", 0));
                reward.setCooldownGlobal(CooldownRule.parse(r.getString("cooldown-global")));
                reward.setCooldownPlayer(CooldownRule.parse(r.getString("cooldown-player")));
                reward.setAlternativeId(r.getString("alternative"));
                crate.getRewards().add(reward);
            }
        }
        return crate;
    }

    private static void write(ConfigurationSection s, Crate crate) {
        s.set("display-name", crate.getDisplayName());
        s.set("block-material", crate.getBlockMaterial().name());
        s.set("key-id", crate.getKeyId());
        s.set("animation-duration-ticks", crate.getAnimationDurationTicks());
        s.set("animation-type", crate.getAnimationType() == null ? null : crate.getAnimationType().name());
        s.set("rarity-weights-enabled", crate.getRarityWeightsEnabled());
        s.set("hologram-lines", crate.getHologramLines());
        s.set("description", crate.getDescription());
        s.set("crate-item", crate.getCrateItem());
        s.set("crate-item-stackable", crate.isCrateItemStackable());
        s.set("knockback-enabled", crate.isKnockbackEnabled());
        s.set("permission-required", crate.isPermissionRequired());
        s.set("open-commands", crate.getOpenCommands());
        s.set("hologram-enabled", crate.isHologramEnabled());
        s.set("open-limit-enabled", crate.isOpenLimitEnabled());
        s.set("open-limit-cooldown-seconds", crate.getOpenLimitCooldownSeconds());
        s.set("open-limit-amount", crate.getOpenLimitAmount());
        s.set("cooldown-global", crate.getCooldownGlobal().serialize());
        s.set("cooldown-player", crate.getCooldownPlayer().serialize());
        s.set("model-id", crate.getModelId());
        s.set("model-yaw", crate.getModelYaw());
        s.set("model-idle-animation", crate.getModelIdleAnimation());
        s.set("model-open-animation", crate.getModelOpenAnimation());
        s.set("nexo-model-id", crate.getNexoModelId());
        s.set("nexo-model-yaw", crate.getNexoModelYaw());
        s.set("effects.particles", crate.isParticlesEnabled());
        s.set("effects.particle", crate.getParticle());
        s.set("effects.shape", crate.getParticleShape() == null ? null : crate.getParticleShape().name());
        s.set("effects.rewards", crate.isRewardsDisplayEnabled());
        s.set("effects.rewards-count", crate.getRewardsDisplayCount());
        Vector offset = crate.getHologramOffset();
        if (offset != null) {
            s.set("hologram-offset.x", offset.getX());
            s.set("hologram-offset.y", offset.getY());
            s.set("hologram-offset.z", offset.getZ());
        }
        for (CrateReward reward : crate.getRewards()) {
            String path = "rewards." + reward.getId();
            s.set(path + ".item", reward.getDisplayItem());
            s.set(path + ".chance", null);
            s.set(path + ".weight", reward.getWeight());
            s.set(path + ".display-name", reward.getDisplayName());
            s.set(path + ".rarity-id", reward.getRarityId());
            s.set(path + ".reward-type", reward.getRewardType().name());
            s.set(path + ".commands", reward.getCommands());
            s.set(path + ".description", reward.getDescription());
            s.set(path + ".broadcast", reward.isBroadcast());
            s.set(path + ".limit-global", reward.getLimitGlobal());
            s.set(path + ".limit-player", reward.getLimitPlayer());
            s.set(path + ".cooldown-global", reward.getCooldownGlobal().serialize());
            s.set(path + ".cooldown-player", reward.getCooldownPlayer().serialize());
            s.set(path + ".alternative", reward.getAlternativeId());
        }
    }
}
