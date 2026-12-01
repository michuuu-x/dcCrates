package pl.dcplugins.crates.command;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import org.bukkit.command.CommandSender;

import java.util.Collection;
import java.util.List;

/**
 * Ponieważ paper-plugin.yml (nowy format Paper Plugin) nie obsługuje sekcji "commands"
 * znanej z klasycznego plugin.yml, rejestracja komend odbywa się przez nowoczesne
 * Brigadier Command API Papera (LifecycleEvents.COMMANDS - zobacz Main#registerCommands).
 * BasicCommand pozwala jednak zachować wygodny, klasyczny styl obsługi (String[] args),
 * dokładnie taki, jak w tradycyjnym CommandExecutor.
 */
public class CratesBasicCommand implements BasicCommand {

    private final CratesCommand delegate;
    private final String label;

    public CratesBasicCommand(CratesCommand delegate, String label) {
        this.delegate = delegate;
        this.label = label;
    }

    @Override
    public void execute(CommandSourceStack source, String[] args) {
        CommandSender sender = source.getSender();
        delegate.onCommand(sender, null, label, args);
    }

    @Override
    public Collection<String> suggest(CommandSourceStack source, String[] args) {
        List<String> result = delegate.onTabComplete(source.getSender(), null, label, args);
        return result == null ? List.of() : result;
    }

    @Override
    public boolean canUse(CommandSender sender) {
        return true;
    }
}
