package pl.dcplugins.crates.gui;

import org.bukkit.entity.Player;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.model.CooldownRule;
import pl.dcplugins.crates.service.InputRequestService;

import java.util.List;
import java.util.function.Consumer;

/**
 * Wybór cooldownu w edytorach (nagrody i skrzynki): okno z opcjami brak / codziennie / własny czas,
 * a przy własnym czasie - drugie okno z liczbą sekund.
 */
final class CooldownPicker {

    private static final String NONE = "none";
    private static final String DAILY = "daily";
    private static final String CUSTOM = "custom";

    private CooldownPicker() {
    }

    static void pick(Player player, InputRequestService input, MessagesManager messages, CooldownRule current,
                     Consumer<CooldownRule> onPick) {
        String currentId = switch (current.mode()) {
            case NONE -> NONE;
            case DAILY -> DAILY;
            case CUSTOM -> CUSTOM;
        };
        input.requestChoice(player, messages.raw("input.prompt-cooldown"), List.of(
                new InputRequestService.Choice(NONE, messages.raw("editor.cooldown-none")),
                new InputRequestService.Choice(DAILY, messages.raw("editor.cooldown-daily"),
                        messages.raw("input.cooldown-daily-description")),
                new InputRequestService.Choice(CUSTOM, messages.raw("editor.cooldown-custom"))
        ), currentId, id -> {
            switch (id) {
                case DAILY -> onPick.accept(CooldownRule.DAILY);
                case CUSTOM -> input.requestNumber(player, messages.raw("editor.prompt-cooldown-seconds"),
                        seconds -> onPick.accept(CooldownRule.custom(seconds.longValue())));
                default -> onPick.accept(CooldownRule.NONE);
            }
        });
    }
}
