package pl.dcplugins.crates.service;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.model.Crate;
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
    private final RewardService rewardService;
    private final NumberFormatter numbers;
    private final RewardLimitService limits;
    private final CooldownService cooldowns;

    public RewardPresentationService(RaritiesConfig raritiesConfig, MessagesManager messages,
                                     RewardService rewardService, NumberFormatter numbers,
                                     RewardLimitService limits, CooldownService cooldowns) {
        this.limits = limits;
        this.cooldowns = cooldowns;
        this.raritiesConfig = raritiesConfig;
        this.messages = messages;
        this.rewardService = rewardService;
        this.numbers = numbers;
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

    /** Item z pełnym lore dla graczy (podgląd, animacje): rzadkość, typ COMMAND i realna szansa (%). */
    public ItemStack buildDetailed(Crate crate, CrateReward reward) {
        return buildDetailed(crate, reward, false, null);
    }

    /** Jak {@link #buildDetailed(Crate, CrateReward, boolean, Player)} bez gracza. */
    public ItemStack buildDetailed(Crate crate, CrateReward reward, boolean withWeight) {
        return buildDetailed(crate, reward, withWeight, null);
    }

    /**
     * Item z pełnym lore - opis nagrody, rzadkość (jeśli przypisana), typ nagrody (jeśli COMMAND), waga (tylko
     * w edytorze, {@code withWeight}), realna szansa (%) oraz limity i cooldown nagrody dla gracza {@code viewer}.
     */
    public ItemStack buildDetailed(Crate crate, CrateReward reward, boolean withWeight, Player viewer) {
        Rarity rarity = raritiesConfig.get(reward.getRarityId());
        List<String> lore = new ArrayList<>();
        for (String line : reward.getDescription()) {
            lore.add(messages.raw("item.reward-lore-description").replace("<line>", line));
        }
        if (rarity != null) {
            lore.add(messages.raw("item.reward-lore-rarity").replace("<rarity>", rarity.getDisplayName()));
        }
        if (reward.getRewardType() == RewardType.COMMAND) {
            lore.add(messages.raw("item.reward-lore-command-type"));
        }
        if (withWeight) {
            lore.add(messages.raw("item.reward-lore-weight")
                    .replace("<weight>", numbers.format(reward.getWeight()))
                    .replace("<total-weight>", numbers.format(rewardService.totalWeight(crate))));
        }
        lore.add(messages.raw("item.reward-lore-chance").replace("<chance>", formatChance(crate, reward)));
        addLimitLines(lore, crate, reward, viewer);

        ItemBuilder builder = new ItemBuilder(reward.getDisplayItem())
                .name(reward.getDisplayName())
                .lore(lore);
        if (rarity != null && rarity.isGlow()) {
            builder.glow(true);
        }
        return builder.build();
    }

    /** Linie limitów (pozostało / limit), cooldownu i niedostępności nagrody. */
    private void addLimitLines(List<String> lore, Crate crate, CrateReward reward, Player viewer) {
        if (reward.getLimitGlobal() > 0) {
            lore.add(messages.raw("item.reward-lore-limit-global")
                    .replace("<remaining>", numbers.format(limits.globalRemaining(crate, reward)))
                    .replace("<limit>", numbers.format(reward.getLimitGlobal())));
        }
        if (reward.getLimitPlayer() > 0) {
            int remaining = viewer == null ? reward.getLimitPlayer() : limits.playerRemaining(viewer, crate, reward);
            lore.add(messages.raw("item.reward-lore-limit-player")
                    .replace("<remaining>", numbers.format(remaining))
                    .replace("<limit>", numbers.format(reward.getLimitPlayer())));
        }
        long cooldown = limits.cooldownSeconds(viewer, crate, reward);
        if (cooldown > 0) {
            lore.add(messages.raw("item.reward-lore-cooldown").replace("<time>", cooldowns.format(cooldown)));
        }
        if (reward.isTracked() && !limits.isAvailable(viewer, crate, reward)) {
            CrateReward alternative = crate.getReward(reward.getAlternativeId());
            lore.add(alternative == null
                    ? messages.raw("item.reward-lore-unavailable")
                    : messages.raw("item.reward-lore-alternative").replace("<reward>", alternative.getDisplayName()));
        }
    }

    /** Realna szansa nagrody (%) w zapisie z config.yml (number-formatting). */
    public String formatChance(Crate crate, CrateReward reward) {
        return numbers.format(rewardService.chancePercent(crate, reward));
    }

    /** Waga w zapisie z config.yml (number-formatting). */
    public String formatWeight(double weight) {
        return numbers.format(weight);
    }

    /** Suma wag nagród skrzynki, które mogą wypaść. */
    public double totalWeight(Crate crate) {
        return rewardService.totalWeight(crate);
    }

    public Rarity getRarity(CrateReward reward) {
        return raritiesConfig.get(reward.getRarityId());
    }
}
