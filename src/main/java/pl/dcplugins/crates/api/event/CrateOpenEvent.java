package pl.dcplugins.crates.api.event;

import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerEvent;
import org.jetbrains.annotations.NotNull;
import pl.dcplugins.crates.model.Crate;

/**
 * Gracz otwiera skrzynkę - wywoływane przed pobraniem kluczy. Anulowanie przerywa otwarcie
 * (klucze zostają u gracza).
 */
public class CrateOpenEvent extends PlayerEvent implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Crate crate;
    private final int amount;
    private final boolean free;
    private boolean cancelled;

    public CrateOpenEvent(@NotNull Player player, @NotNull Crate crate, int amount, boolean free) {
        super(player);
        this.crate = crate;
        this.amount = amount;
        this.free = free;
    }

    /** Otwierana skrzynka. */
    public @NotNull Crate getCrate() {
        return crate;
    }

    /** Ile skrzynek gracz otwiera naraz (1 = zwykłe otwarcie). */
    public int getAmount() {
        return amount;
    }

    /** Czy otwarcie jest bez klucza (komenda /crates open). */
    public boolean isFree() {
        return free;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public @NotNull HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
