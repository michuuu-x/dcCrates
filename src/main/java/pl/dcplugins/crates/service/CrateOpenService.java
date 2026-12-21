package pl.dcplugins.crates.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.api.event.CrateOpenEvent;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.gui.CrateOpeningGui;
import pl.dcplugins.crates.model.AnimationType;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.util.PluginLogger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Otwieranie skrzynek: sprawdzenie warunków (nagrody, wolne sloty, limit otwierania, cooldown skrzynki,
 * {@link CrateOpenEvent}), pobranie kluczy, losowanie z limitami nagród i animacje. Samo wydanie nagrody
 * robi {@link RewardGrantService}.
 */
public class CrateOpenService {

    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final MessagesManager messages;
    private final KeyService keyService;
    private final RewardService rewardService;
    private final RewardPresentationService presentationService;
    private final OpenLimitService openLimitService;
    private final RewardLimitService rewardLimits;
    private final CrateCooldownService crateCooldowns;
    private final CooldownService cooldowns;
    private final RewardGrantService grantService;
    private final NumberFormatter numbers;
    private final PluginLogger logger;
    /** Bloki z trwającą animacją WORLD (klucz bloku -> liczba animacji), np. do chowania efektów skrzyni. */
    private final Map<String, Integer> worldAnimations = new HashMap<>();

    public CrateOpenService(JavaPlugin plugin, ConfigManager configManager, MessagesManager messages,
                            KeyService keyService, RewardService rewardService, RewardPresentationService presentationService,
                            OpenLimitService openLimitService, RewardLimitService rewardLimits,
                            CrateCooldownService crateCooldowns, CooldownService cooldowns, RewardGrantService grantService,
                            NumberFormatter numbers, PluginLogger logger) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.messages = messages;
        this.keyService = keyService;
        this.rewardService = rewardService;
        this.presentationService = presentationService;
        this.openLimitService = openLimitService;
        this.rewardLimits = rewardLimits;
        this.crateCooldowns = crateCooldowns;
        this.cooldowns = cooldowns;
        this.grantService = grantService;
        this.numbers = numbers;
        this.logger = logger;
    }

    /** Czy nad tym blokiem trwa teraz animacja WORLD. */
    public boolean isWorldAnimationRunning(Location block) {
        return worldAnimations.containsKey(blockKey(block));
    }

    private static String blockKey(Location location) {
        return location.getWorld().getName() + ";" + location.getBlockX() + ";" + location.getBlockY() + ";" + location.getBlockZ();
    }

    public boolean hasKey(Player player, Crate crate) {
        CrateKey key = keyRequired(crate);
        if (key == null) return false;
        return keyService.countKeys(player, key.getId()) >= 1;
    }

    public CrateKey keyRequired(Crate crate) {
        if (crate.getKeyId() == null) return null;
        return keyService.getKeysConfig().get(crate.getKeyId());
    }

    /** Liczba kluczy tej skrzynki u gracza (0, gdy skrzynka nie ma klucza). */
    public int countKeys(Player player, Crate crate) {
        CrateKey key = keyRequired(crate);
        return key == null ? 0 : keyService.countKeys(player, key.getId());
    }

    /** Tryb animacji skrzynki: jej własne nadpisanie albo domyślny z config.yml. */
    public AnimationType effectiveAnimationType(Crate crate) {
        return crate.getAnimationType() != null ? crate.getAnimationType() : configManager.getDefaultAnimationType();
    }

    /**
     * Sprawdza warunki i pobiera 1 klucz (z komunikatem, gdy się nie da).
     *
     * @return czy skrzynkę można otworzyć
     */
    public boolean consumeSingleKey(Player player, Crate crate) {
        if (!checkOpen(player, crate, 1, false)) {
            return false;
        }
        CrateKey key = keyRequired(crate);
        if (key == null || !keyService.removeKeys(player, key.getId(), 1)) {
            sendNoKey(player);
            return false;
        }
        recordOpen(player, crate);
        return true;
    }

    /** Otwarcie bez klucza (komenda /crates open): te same warunki, bez pobierania klucza. */
    public boolean startFree(Player player, Crate crate) {
        if (!checkOpen(player, crate, 1, true)) {
            return false;
        }
        recordOpen(player, crate);
        return true;
    }

    /** Wydaje nagrody otwarcia: jedna — jak zwykłe otwarcie, kilka — jak masowe (z podsumowaniem). */
    public void grantRewards(Player player, Crate crate, List<CrateReward> rewards) {
        if (rewards.size() == 1) {
            giveReward(player, crate, rewards.getFirst());
        } else {
            finishMassOpen(player, crate, rewards);
        }
    }

    /** Wszystkie warunki otwarcia przed pobraniem kluczy, na końcu {@link CrateOpenEvent}. */
    private boolean checkOpen(Player player, Crate crate, int amount, boolean free) {
        if (!checkRollableRewards(player, crate) || !checkFreeSlots(player) || !checkOpenLimit(player, crate)
                || !checkCrateCooldown(player, crate)) {
            return false;
        }
        CrateOpenEvent event = new CrateOpenEvent(player, crate, amount, free);
        Bukkit.getPluginManager().callEvent(event);
        return !event.isCancelled();
    }

    private void recordOpen(Player player, Crate crate) {
        openLimitService.recordOpen(player.getUniqueId(), crate.getId());
        crateCooldowns.recordOpen(player, crate);
    }

    /**
     * Czy cokolwiek może teraz wypaść graczowi (waga > 0, limity i cooldowny nagród); jeśli nie -
     * komunikat i otwieranie przerwane, zanim zabierze klucz.
     */
    private boolean checkRollableRewards(Player player, Crate crate) {
        if (rewardService.rollable(crate.getRewards()).isEmpty()) {
            logger.warn("Skrzynka " + crate.getId() + " nie posiada nagród z wagą > 0.");
            messages.send(player, "crate.no-rewards");
            return false;
        }
        if (!rewardService.hasRollable(crate, player)) {
            messages.send(player, "crate.no-rewards-available");
            return false;
        }
        return true;
    }

    /** Cooldown skrzynki (globalny i gracza), zapisywany w bazie. */
    private boolean checkCrateCooldown(Player player, Crate crate) {
        if (crateCooldowns.bypasses(player)) return true;
        long global = crateCooldowns.globalSeconds(crate);
        if (global > 0) {
            messages.send(player, "crate.cooldown-global", cooldowns.placeholders(global));
            return false;
        }
        long own = crateCooldowns.playerSeconds(player, crate);
        if (own > 0) {
            messages.send(player, "crate.cooldown-player", cooldowns.placeholders(own));
            return false;
        }
        return true;
    }

    /**
     * Czy gracz ma w ekwipunku (bez zbroi i drugiej ręki) co najmniej {@code crate.min-free-slots} wolnych slotów;
     * jeśli nie - komunikat {@code crate.inventory-full} i otwieranie przerwane, zanim zabierze klucz.
     */
    private boolean checkFreeSlots(Player player) {
        int required = configManager.getMinFreeSlots();
        if (required <= 0) {
            return true;
        }
        int free = 0;
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null || item.isEmpty()) free++;
        }
        if (free >= required) {
            return true;
        }
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("slots", numbers.format(required));
        messages.send(player, "crate.inventory-full", placeholders);
        return false;
    }

    /**
     * Opcjonalny limit otwierania (cooldown + ilość w oknie czasowym, w pamięci). Po przekroczeniu
     * komunikat z pozostałym czasem i {@code false}.
     */
    private boolean checkOpenLimit(Player player, Crate crate) {
        if (!crate.isOpenLimitEnabled()) {
            return true;
        }
        long remaining = openLimitService.secondsUntilNextOpen(
                player.getUniqueId(), crate.getId(), crate.getOpenLimitCooldownSeconds(), crate.getOpenLimitAmount());
        if (remaining > 0) {
            messages.send(player, "crate.open-limit-reached", cooldowns.placeholders(remaining));
            return false;
        }
        return true;
    }

    /** Losuje nagrodę dla gracza (z limitami i cooldownami) i od razu zapisuje wygraną. */
    private CrateReward rollFor(Player player, Crate crate) {
        CrateReward reward = rewardService.roll(crate, player);
        rewardLimits.recordWin(player, crate, reward);
        return reward;
    }

    /**
     * Losuje z góry {@code amount} nagród (masowe otwieranie i ROLL - przed animacją). Każda wygrana jest
     * zapisywana od razu, więc limity działają też w obrębie jednej paczki.
     */
    public List<CrateReward> rollBatch(Player player, Crate crate, int amount) {
        List<CrateReward> result = new ArrayList<>();
        for (int i = 0; i < amount; i++) {
            result.add(rollFor(player, crate));
        }
        return result;
    }

    /**
     * Otwarcie z animacją - pobiera 1 klucz, losuje nagrodę z góry i uruchamia animację GUI (menus/opening.yml)
     * albo WORLD (ItemDisplay nad blokiem; bez bloku - GUI).
     *
     * @param worldLocation blok skrzynki dla trybu WORLD albo {@code null}
     * @param openingMenu   tworzy menu animacji GUI - dopiero po pobraniu klucza, tylko w trybie GUI
     */
    public void openWithAnimation(Player player, Crate crate, Location worldLocation, Supplier<CrateOpeningGui> openingMenu) {
        if (consumeSingleKey(player, crate)) {
            runAnimation(player, crate, worldLocation, openingMenu);
        }
    }

    /** Jak {@link #openWithAnimation}, ale bez klucza (komenda /crates open). */
    public void openFreeWithAnimation(Player player, Crate crate, Location worldLocation, Supplier<CrateOpeningGui> openingMenu) {
        if (startFree(player, crate)) {
            runAnimation(player, crate, worldLocation, openingMenu);
        }
    }

    private void runAnimation(Player player, Crate crate, Location worldLocation, Supplier<CrateOpeningGui> openingMenu) {
        CrateReward finalReward = rollFor(player, crate);

        if (effectiveAnimationType(crate) == AnimationType.WORLD && worldLocation != null) {
            player.closeInventory();
            String blockKey = blockKey(worldLocation);
            worldAnimations.merge(blockKey, 1, Integer::sum);
            ItemDisplayRouletteAnimation animation = new ItemDisplayRouletteAnimation(
                    plugin, configManager, messages, worldLocation, player, crate.getRewards(), rewardService, presentationService,
                    finalReward, reward -> {
                        worldAnimations.computeIfPresent(blockKey, (key, count) -> count > 1 ? count - 1 : null);
                        giveReward(player, crate, reward);
                    }
            );
            animation.start();
            return;
        }

        CrateOpeningGui menu = openingMenu.get();
        player.openInventory(menu.getInventory());
        Inventory animationInventory = menu.getInventory();
        int duration = crate.getAnimationDurationTicks() > 0 ? crate.getAnimationDurationTicks() : configManager.getAnimationDurationTicks();
        CrateOpenAnimation animation = new CrateOpenAnimation(
                plugin, player, animationInventory, menu.rouletteSlots(), menu.finalSlot(), crate, rewardService, presentationService,
                finalReward, duration, configManager.getAnimationIntervalTicks(),
                safeSound(configManager.getSoundTick()), safeSound(configManager.getSoundFinish()),
                (float) configManager.getSoundTickVolume(), (float) configManager.getSoundTickPitch(),
                (float) configManager.getSoundFinishVolume(), (float) configManager.getSoundFinishPitch(),
                reward -> {
                    menu.unlockClose();
                    giveReward(player, crate, reward);
                    menu.closeLater(plugin, player, menu.closeDelayTicks());
                }
        );
        animation.start();
    }

    /** Otwarcie natychmiastowe (bez animacji) - pobiera 1 klucz i od razu wydaje nagrodę. */
    public void openInstant(Player player, Crate crate) {
        if (consumeSingleKey(player, crate)) {
            giveReward(player, crate, rollFor(player, crate));
        }
    }

    /**
     * Sprawdza i pobiera klucze do masowego otwarcia. Losowanie robi {@link #rollBatch}, a wydanie
     * {@link #finishMassOpen} po animacji.
     *
     * @return liczba skrzynek, które faktycznie da się otworzyć (0, jeśli brak kluczy)
     */
    public int tryConsumeKeysForMass(Player player, Crate crate, int requestedAmount) {
        CrateKey key = keyRequired(crate);
        if (key == null) {
            if (checkRollableRewards(player, crate)) sendNoKey(player);
            return 0;
        }
        int owned = keyService.countKeys(player, key.getId());
        int toOpen = Math.min(requestedAmount, owned);
        if (toOpen <= 0) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("amount", String.valueOf(owned));
            messages.send(player, "crate.not-enough-keys", placeholders);
            return 0;
        }
        if (!checkOpen(player, crate, toOpen, false) || !keyService.removeKeys(player, key.getId(), toOpen)) {
            return 0;
        }
        recordOpen(player, crate);
        return toOpen;
    }

    /**
     * Wydaje nagrody wylosowane w masowym otwieraniu i wysyła podsumowanie. Komendy skrzyni
     * ("Komendy po otwarciu") raz na całą paczkę.
     */
    public void finishMassOpen(Player player, Crate crate, List<CrateReward> rewards) {
        int given = grantAll(player, crate, rewards);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("amount", String.valueOf(given));
        messages.send(player, "crate.mass-open-summary", placeholders);
    }

    /**
     * Szybkie otwieranie (SHIFT + PPM): bez podglądu i animacji za wszystkie klucze (najwyżej
     * {@code quick-open.max-amount}), nagrody wypisane na czacie.
     */
    public void quickOpenAll(Player player, Crate crate) {
        int owned = countKeys(player, crate);
        if (owned <= 0) {
            if (checkRollableRewards(player, crate)) sendNoKey(player);
            return;
        }
        int max = configManager.getQuickOpenMaxAmount();
        int opened = tryConsumeKeysForMass(player, crate, max > 0 ? Math.min(owned, max) : owned);
        if (opened <= 0) {
            return;
        }
        List<CrateReward> rewards = rollBatch(player, crate, opened);
        grantAll(player, crate, rewards);
        sendQuickOpenSummary(player, crate, opened, rewards);
    }

    /** Nagłówek z liczbą otwartych skrzynek i po jednej linii na każdą wylosowaną nagrodę (z liczbą trafień). */
    private void sendQuickOpenSummary(Player player, Crate crate, int opened, List<CrateReward> rewards) {
        Map<CrateReward, Integer> counts = new LinkedHashMap<>();
        for (CrateReward reward : rewards) {
            if (reward != null) counts.merge(reward, 1, Integer::sum);
        }
        Map<String, String> header = new HashMap<>();
        header.put("amount", numbers.format(opened));
        header.put("crate", crate.getDisplayName());
        messages.send(player, "crate.quick-open-summary", header);

        counts.entrySet().stream()
                .sorted(Map.Entry.<CrateReward, Integer>comparingByValue().reversed())
                .forEach(entry -> {
                    Map<String, String> line = new HashMap<>();
                    line.put("count", numbers.format(entry.getValue()));
                    line.put("reward", entry.getKey().getDisplayName());
                    messages.send(player, "crate.quick-open-reward", line);
                });
    }

    /** Wydaje nagrody paczki otwarć; komendy skrzyni raz na całą paczkę. */
    private int grantAll(Player player, Crate crate, List<CrateReward> rewards) {
        int given = 0;
        for (CrateReward reward : rewards) {
            if (reward == null) continue;
            grantService.grant(player, crate, reward);
            given++;
        }
        if (given > 0) {
            grantService.runOpenCommands(player, crate);
        }
        return given;
    }

    private void giveReward(Player player, Crate crate, CrateReward reward) {
        if (reward == null) {
            logger.warn("Skrzynka " + crate.getId() + " nie posiada żadnych nagród w puli.");
            return;
        }
        grantService.grant(player, crate, reward);
        grantService.runOpenCommands(player, crate);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("reward", reward.getDisplayName());
        messages.send(player, "crate.reward-received", placeholders);
    }

    private void sendNoKey(Player player) {
        messages.send(player, "crate.no-key");
    }

    private Sound safeSound(String raw) {
        return pl.dcplugins.crates.util.SoundUtil.resolve(raw, Sound.UI_BUTTON_CLICK);
    }
}
