package pl.dcplugins.crates.service;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateCooldownRepository;
import pl.dcplugins.crates.model.RewardStatsRepository;

/**
 * Cooldowny otwierania skrzynek zapisywane w bazie (przetrwają restart): globalny - po każdym otwarciu
 * skrzynki przez kogokolwiek, i gracza - po jego otwarciu. {@code dccrates.bypass.cooldown} je pomija.
 */
public class CrateCooldownService {

    private final CrateCooldownRepository repository;
    private final CooldownService cooldowns;

    public CrateCooldownService(CrateCooldownRepository repository, CooldownService cooldowns) {
        this.repository = repository;
        this.cooldowns = cooldowns;
    }

    /** Pozostały cooldown globalny skrzynki w sekundach. */
    public long globalSeconds(Crate crate) {
        return cooldowns.remainingSeconds(crate.getCooldownGlobal(),
                repository.lastOpen(RewardStatsRepository.GLOBAL, crate.getId()));
    }

    /** Pozostały cooldown gracza dla skrzynki w sekundach. */
    public long playerSeconds(OfflinePlayer player, Crate crate) {
        if (player == null) return 0;
        return cooldowns.remainingSeconds(crate.getCooldownPlayer(),
                repository.lastOpen(player.getUniqueId().toString(), crate.getId()));
    }

    /** Czy gracz pomija cooldowny skrzynek. */
    public boolean bypasses(Player player) {
        return player.hasPermission(RewardLimitService.BYPASS_COOLDOWN);
    }

    /** Zapisuje otwarcie (tylko gdy skrzynka ma cooldown). */
    public void recordOpen(Player player, Crate crate) {
        long now = System.currentTimeMillis();
        if (crate.getCooldownGlobal().isActive()) {
            repository.setLastOpen(RewardStatsRepository.GLOBAL, crate.getId(), now);
        }
        if (crate.getCooldownPlayer().isActive()) {
            repository.setLastOpen(player.getUniqueId().toString(), crate.getId(), now);
        }
    }
}
