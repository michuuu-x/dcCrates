package pl.dcplugins.crates.command;

import pl.dcplugins.crates.service.CooldownService;
import pl.dcplugins.crates.service.CrateBlockBinder;
import pl.dcplugins.crates.service.KeyDeliveryService;
import pl.dcplugins.crates.service.NumberFormatter;
import pl.dcplugins.crates.service.RewardLimitService;

/**
 * Serwisy komendy /crates dla limitów, cooldownów, kluczy i wiązania bloków (jeden parametr zamiast
 * sześciu w konstruktorze {@link CratesCommand}).
 */
public record CommandExtras(NumberFormatter numbers, CooldownService cooldowns, RewardLimitService rewardLimits,
                            KeyDeliveryService keyDelivery, CrateBlockBinder binder, CrateActionCommand actions) {
}
