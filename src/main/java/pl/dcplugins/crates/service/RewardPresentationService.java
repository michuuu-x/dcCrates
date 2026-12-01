package pl.dcplugins.crates.service;

import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.Rarity;
import pl.dcplugins.crates.model.RewardType;
import pl.dcplugins.crates.util.ItemBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Buduje finalny ItemStack prezentujący nagrodę (w GUI podglądu, liście nagród i animacjach),
 * doklejając linię lore z rzadkością (jeśli przypisana) i typem nagrody (dla COMMAND) oraz
 * stosując efekt świecenia rzadkości.
 */
public class RewardPresentationService {

    private final RaritiesConfig raritiesConfig;
    private final MessagesManager messages;

    public RewardPresentationService(RaritiesConfig raritiesConfig, MessagesManager messages) {
        this.raritiesConfig = raritiesConfig;
        this.messages = messages;
    }

    /**
     * Buduje item do wyświetlenia w GUI/animacji - bez dodatkowego lore (np. do slotów
     * "kręcącej się" ruletki, gdzie liczy się tylko szybki podgląd wyglądu).
     */
    public ItemStack buildSimple(CrateReward reward) {
        Rarity rarity = raritiesConfig.get(reward.getRarityId());
        ItemBuilder builder = new ItemBuilder(reward.getDisplayItem()).name(reward.getDisplayName());
        if (rarity != null && rarity.isGlow()) {
            builder.glow(true);
        }
        return builder.build();
    }

    /**
     * Buduje item do wyświetlenia z pełnym lore - rzadkość (jeśli przypisana), typ nagrody
     * (jeśli COMMAND) i szansa (%).
     */
    public ItemStack buildDetailed(CrateReward reward) {
        Rarity rarity = raritiesConfig.get(reward.getRarityId());
        List<String> lore = new ArrayList<>();
        if (rarity != null) {
            lore.add(messages.raw("item.reward-lore-rarity").replace("<rarity>", rarity.getDisplayName()));
        }
        if (reward.getRewardType() == RewardType.COMMAND) {
            lore.add(messages.raw("item.reward-lore-command-type"));
        }
        lore.add(messages.raw("item.reward-lore-chance").replace("<chance>", String.valueOf(reward.getChance())));

        ItemBuilder builder = new ItemBuilder(reward.getDisplayItem())
                .name(reward.getDisplayName())
                .lore(lore);
        if (rarity != null && rarity.isGlow()) {
            builder.glow(true);
        }
        return builder.build();
    }

    public Rarity getRarity(CrateReward reward) {
        return raritiesConfig.get(reward.getRarityId());
    }
}
