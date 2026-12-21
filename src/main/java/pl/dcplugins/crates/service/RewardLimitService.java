package pl.dcplugins.crates.service;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.RewardStatsRepository;
import pl.dcplugins.crates.model.RewardStatsRepository.Stat;

/**
 * Limity wygranych i cooldowny nagród (globalne - cały serwer, i dla gracza). Nagroda zablokowana limitem
 * albo cooldownem nie wypada (albo zamiast niej wypada nagroda zastępcza). Uprawnienia
 * {@code dccrates.bypass.limit} i {@code dccrates.bypass.cooldown} pomijają blokady gracza.
 */
public class RewardLimitService {

    public static final String BYPASS_LIMIT = "dccrates.bypass.limit";
    public static final String BYPASS_COOLDOWN = "dccrates.bypass.cooldown";
    /** Brak limitu (wartość pozostałych wygranych). */
    public static final int UNLIMITED = -1;

    private final RewardStatsRepository stats;
    private final CooldownService cooldowns;

    public RewardLimitService(RewardStatsRepository stats, CooldownService cooldowns) {
        this.stats = stats;
        this.cooldowns = cooldowns;
    }

    /** Czy nagroda może teraz wypaść temu graczowi ({@code player == null} = tylko blokady globalne). */
    public boolean isAvailable(Player player, Crate crate, CrateReward reward) {
        if (!reward.isTracked()) return true;
        boolean bypassLimit = player != null && player.hasPermission(BYPASS_LIMIT);
        boolean bypassCooldown = player != null && player.hasPermission(BYPASS_COOLDOWN);
        if (!bypassLimit && (globalRemaining(crate, reward) == 0 || playerRemaining(player, crate, reward) == 0)) {
            return false;
        }
        return bypassCooldown || cooldownSeconds(player, crate, reward) <= 0;
    }

    /** Ile wygranych zostało na serwerze ({@link #UNLIMITED} = bez limitu). */
    public int globalRemaining(Crate crate, CrateReward reward) {
        if (reward.getLimitGlobal() <= 0) return UNLIMITED;
        Stat stat = stats.get(RewardStatsRepository.GLOBAL, crate.getId(), reward.getId());
        return Math.max(0, reward.getLimitGlobal() - stat.wins());
    }

    /** Ile wygranych zostało graczowi ({@link #UNLIMITED} = bez limitu lub brak gracza). */
    public int playerRemaining(OfflinePlayer player, Crate crate, CrateReward reward) {
        if (reward.getLimitPlayer() <= 0 || player == null) return UNLIMITED;
        Stat stat = stats.get(player.getUniqueId().toString(), crate.getId(), reward.getId());
        return Math.max(0, reward.getLimitPlayer() - stat.wins());
    }

    /** Pozostały cooldown nagrody w sekundach - dłuższy z globalnego i gracza (0 = dostępna). */
    public long cooldownSeconds(OfflinePlayer player, Crate crate, CrateReward reward) {
        long global = cooldowns.remainingSeconds(reward.getCooldownGlobal(),
                stats.get(RewardStatsRepository.GLOBAL, crate.getId(), reward.getId()).lastWin());
        if (player == null) return global;
        long own = cooldowns.remainingSeconds(reward.getCooldownPlayer(),
                stats.get(player.getUniqueId().toString(), crate.getId(), reward.getId()).lastWin());
        return Math.max(global, own);
    }

    /** Zapisuje wygraną (tylko nagrody z limitem albo cooldownem). */
    public void recordWin(Player player, Crate crate, CrateReward reward) {
        if (reward == null || !reward.isTracked()) return;
        long now = System.currentTimeMillis();
        stats.recordWin(RewardStatsRepository.GLOBAL, crate.getId(), reward.getId(), now);
        if (player != null) {
            stats.recordWin(player.getUniqueId().toString(), crate.getId(), reward.getId(), now);
        }
    }

    /** Zeruje limity i cooldowny nagrody dla wszystkich. */
    public void reset(Crate crate, CrateReward reward) {
        stats.reset(crate.getId(), reward.getId());
    }
}
