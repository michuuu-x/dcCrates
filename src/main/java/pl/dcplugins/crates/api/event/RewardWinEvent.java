package pl.dcplugins.crates.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;

/** Gracz dostał nagrodę ze skrzynki - wywoływane tuż po jej wydaniu (przedmiot dodany, komendy wykonane). */
public class RewardWinEvent extends PlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Crate crate;
    private final CrateReward reward;

    public RewardWinEvent(@NotNull Player player, @NotNull Crate crate, @NotNull CrateReward reward) {
        super(player);
        this.crate = crate;
        this.reward = reward;
    }

    public @NotNull Crate getCrate() {
        return crate;
    }

    public @NotNull CrateReward getReward() {
        return reward;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
