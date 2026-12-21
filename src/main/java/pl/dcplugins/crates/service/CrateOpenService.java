package pl.dcplugins.crates.service;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import pl.dcplugins.crates.service.CrateOpenAnimation;
import pl.dcplugins.crates.service.ItemDisplayRouletteAnimation;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.gui.CrateOpeningGui;
import pl.dcplugins.crates.model.AnimationType;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateKey;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.model.RewardType;
import pl.dcplugins.crates.util.PluginLogger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CrateOpenService {

    private final org.bukkit.plugin.java.JavaPlugin plugin;
    private final ConfigManager configManager;
    private final MessagesManager messages;
    private final KeyService keyService;
    private final RewardService rewardService;
    private final RewardPresentationService presentationService;
    private final RaritiesConfig raritiesConfig;
    private final OpenLimitService openLimitService;
    private final NumberFormatter numbers;
    private final PluginLogger logger;
    /** Bloki z trwającą animacją WORLD (klucz bloku -> liczba animacji), np. do chowania efektów skrzyni. */
    private final Map<String, Integer> worldAnimations = new HashMap<>();

    /** Czy nad tym blokiem trwa teraz animacja WORLD. */
    public boolean isWorldAnimationRunning(Location block) {
        return worldAnimations.containsKey(blockKey(block));
    }

    private static String blockKey(Location location) {
        return location.getWorld().getName() + ";" + location.getBlockX() + ";" + location.getBlockY() + ";" + location.getBlockZ();
    }

    public CrateOpenService(org.bukkit.plugin.java.JavaPlugin plugin, ConfigManager configManager, MessagesManager messages,
                             KeyService keyService, RewardService rewardService, RewardPresentationService presentationService,
                             RaritiesConfig raritiesConfig, OpenLimitService openLimitService, NumberFormatter numbers,
                             PluginLogger logger) {
        this.plugin = plugin;
        this.numbers = numbers;
        this.configManager = configManager;
        this.messages = messages;
        this.keyService = keyService;
        this.rewardService = rewardService;
        this.presentationService = presentationService;
        this.raritiesConfig = raritiesConfig;
        this.openLimitService = openLimitService;
        this.logger = logger;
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

    /** Liczba kluczy tej skrzynki w ekwipunku gracza (0, gdy skrzynka nie ma klucza). */
    public int countKeys(Player player, Crate crate) {
        CrateKey key = keyRequired(crate);
        return key == null ? 0 : keyService.countKeys(player, key.getId());
    }

    /** Tryb animacji skrzynki: jej własne nadpisanie albo domyślny z config.yml. */
    public AnimationType effectiveAnimationType(Crate crate) {
        return crate.getAnimationType() != null ? crate.getAnimationType() : configManager.getDefaultAnimationType();
    }

    /**
     * Sprawdza limit otwierania i pobiera 1 klucz (z komunikatem, gdy się nie da).
     *
     * @return czy skrzynkę można otworzyć
     */
    public boolean consumeSingleKey(Player player, Crate crate) {
        if (!checkFreeSlots(player) || !checkOpenLimit(player, crate)) {
            return false;
        }
        CrateKey key = keyRequired(crate);
        if (key == null || !keyService.removeKeys(player, key.getId(), 1)) {
            sendNoKey(player, crate, key);
            return false;
        }
        openLimitService.recordOpen(player.getUniqueId(), crate.getId());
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
     * Sprawdza opcjonalny limit otwierania (cooldown + ilość w oknie czasowym) danej
     * skrzynki. Jeśli limit jest przekroczony, wysyła komunikat z pozostałym czasem
     * i zwraca false - wywołujący powinien przerwać dalsze otwieranie.
     */
    private boolean checkOpenLimit(Player player, Crate crate) {
        if (!crate.isOpenLimitEnabled()) {
            return true;
        }
        long remaining = openLimitService.secondsUntilNextOpen(
                player.getUniqueId(), crate.getId(), crate.getOpenLimitCooldownSeconds(), crate.getOpenLimitAmount());
        if (remaining > 0) {
            Map<String, String> placeholders = new HashMap<>();
            placeholders.put("seconds", String.valueOf(remaining));
            messages.send(player, "crate.open-limit-reached", placeholders);
            return false;
        }
        return true;
    }

    /**
     * Losuje jedną nagrodę dla danej skrzynki, uwzględniając ewentualne nadpisanie
     * (per-skrzynka) lub domyślne globalne ustawienie systemu "Rarity Weights".
     */
    private CrateReward rollForCrate(Crate crate) {
        Boolean override = crate.getRarityWeightsEnabled();
        boolean useWeights = override != null ? override : configManager.isRarityWeightsEnabledByDefault();
        if (useWeights) {
            return rewardService.rollWithRarityWeights(crate.getRewards(), raritiesConfig);
        }
        return rewardService.roll(crate.getRewards());
    }

    /**
     * Losuje z góry `amount` nagród dla danej skrzynki (używane przez masowe otwieranie -
     * losowanie odbywa się raz, przed rozpoczęciem animacji, a nie w jej trakcie).
     */
    public List<CrateReward> rollBatch(Crate crate, int amount) {
        List<CrateReward> result = new ArrayList<>();
        for (int i = 0; i < amount; i++) {
            result.add(rollForCrate(crate));
        }
        return result;
    }

    /**
     * Otwarcie z animacją - konsumuje 1 klucz, losuje finałową nagrodę z góry i uruchamia
     * animację w trybie wynikającym z ustawień skrzynki (nadpisanie) lub globalnej wartości
     * domyślnej z config.yml: GUI - ruletka w osobnym menu (menus/opening.yml), WORLD - ruletka
     * z encji ItemDisplay nad blokiem skrzynki.
     *
     * @param worldLocation lokalizacja fizycznego bloku skrzynki - wymagana dla trybu WORLD,
     *                       może być {@code null}, jeśli skrzynka nie jest fizycznie zbindowana
     *                       (wtedy automatycznie użyty zostanie tryb GUI)
     * @param openingMenu    tworzy menu animacji GUI - dopiero po pobraniu klucza, tylko w trybie GUI
     */
    public void openWithAnimation(Player player, Crate crate, Location worldLocation,
                                  java.util.function.Supplier<CrateOpeningGui> openingMenu) {
        if (!consumeSingleKey(player, crate)) {
            return;
        }

        CrateReward finalReward = rollForCrate(crate);
        AnimationType effectiveType = effectiveAnimationType(crate);

        if (effectiveType == AnimationType.WORLD && worldLocation != null) {
            player.closeInventory();
            String blockKey = blockKey(worldLocation);
            worldAnimations.merge(blockKey, 1, Integer::sum);
            ItemDisplayRouletteAnimation animation = new ItemDisplayRouletteAnimation(
                    plugin, configManager, worldLocation, player, crate.getRewards(), rewardService, presentationService,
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
        List<Integer> slots = menu.rouletteSlots();
        int finalSlot = menu.finalSlot();
        int duration = crate.getAnimationDurationTicks() > 0 ? crate.getAnimationDurationTicks() : configManager.getAnimationDurationTicks();
        int interval = configManager.getAnimationIntervalTicks();
        Sound tick = safeSound(configManager.getSoundTick());
        Sound finish = safeSound(configManager.getSoundFinish());

        CrateOpenAnimation animation = new CrateOpenAnimation(
                plugin, player, animationInventory, slots, finalSlot, crate.getRewards(), rewardService, presentationService,
                finalReward, duration, interval, tick, finish,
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

    /**
     * Otwarcie natychmiastowe (bez animacji) - konsumuje 1 klucz i od razu wydaje nagrodę.
     */
    public void openInstant(Player player, Crate crate) {
        if (!consumeSingleKey(player, crate)) {
            return;
        }
        CrateReward reward = rollForCrate(crate);
        giveReward(player, crate, reward);
    }

    /**
     * Sprawdza i pobiera klucze potrzebne do masowego otwarcia. Faktyczne losowanie nagród
     * odbywa się osobno przez {@link #rollBatch}, a ich wydanie następuje po zakończeniu
     * animacji w {@link #finishMassOpen}.
     *
     * @return liczba skrzynek, które faktycznie da się otworzyć (0, jeśli brak kluczy)
     */
    public int tryConsumeKeysForMass(Player player, Crate crate, int requestedAmount) {
        if (!checkFreeSlots(player) || !checkOpenLimit(player, crate)) {
            return 0;
        }
        CrateKey key = keyRequired(crate);
        if (key == null) {
            sendNoKey(player, crate, null);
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
        if (!keyService.removeKeys(player, key.getId(), toOpen)) {
            return 0;
        }
        openLimitService.recordOpen(player.getUniqueId(), crate.getId());
        return toOpen;
    }

    /**
     * Wydaje graczowi nagrody wylosowane w animacji masowego otwierania i wysyła podsumowanie.
     * Globalne komendy skrzyni ("Komendy po otwarciu") wykonywane są raz na całą paczkę,
     * a nie osobno dla każdej otwartej skrzyni.
     */
    public void finishMassOpen(Player player, Crate crate, List<CrateReward> rewards) {
        int given = grantAll(player, crate, rewards);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("amount", String.valueOf(given));
        messages.send(player, "crate.mass-open-summary", placeholders);
    }

    /**
     * Szybkie otwieranie (SHIFT + PPM na skrzynkę): bez podglądu i animacji otwiera skrzynkę za wszystkie posiadane
     * klucze (najwyżej {@code quick-open.max-amount}), wydaje nagrody i wypisuje je na czacie.
     */
    public void quickOpenAll(Player player, Crate crate) {
        if (crate.getRewards().isEmpty()) {
            logger.warn("Skrzynka " + crate.getId() + " nie posiada żadnych nagród w puli.");
            messages.send(player, "crate.no-rewards");
            return;
        }
        int owned = countKeys(player, crate);
        if (owned <= 0) {
            sendNoKey(player, crate, keyRequired(crate));
            return;
        }
        int max = configManager.getQuickOpenMaxAmount();
        int opened = tryConsumeKeysForMass(player, crate, max > 0 ? Math.min(owned, max) : owned);
        if (opened <= 0) {
            return;
        }
        List<CrateReward> rewards = rollBatch(crate, opened);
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

    /** Wydaje nagrody paczki otwarć; komendy skrzyni ("Komendy po otwarciu") raz na całą paczkę. */
    private int grantAll(Player player, Crate crate, List<CrateReward> rewards) {
        int given = 0;
        for (CrateReward reward : rewards) {
            if (reward == null) continue;
            grantReward(player, reward);
            given++;
        }
        if (given > 0) {
            runOpenCommands(player, crate);
        }
        return given;
    }

    private void giveReward(Player player, Crate crate, CrateReward reward) {
        if (reward == null) {
            logger.warn("Skrzynka " + crate.getId() + " nie posiada żadnych nagród w puli.");
            return;
        }
        grantReward(player, reward);
        runOpenCommands(player, crate);
        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("reward", reward.getDisplayName());
        messages.send(player, "crate.reward-received", placeholders);
    }

    /**
     * Wykonuje komendy przypisane do skrzyni jako całości (niezależnie od nagrody),
     * ustawione w edytorze przez "Komendy po otwarciu".
     */
    private void runOpenCommands(Player player, Crate crate) {
        for (String command : crate.getOpenCommands()) {
            if (command == null || command.isBlank()) continue;
            String parsed = command.replace("%player%", player.getName());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
        }
    }

    /**
     * Faktycznie realizuje nagrodę zgodnie z jej typem: ITEM - dodaje czysty przedmiot
     * (bez lore prezentacyjnego z GUI/animacji) do ekwipunku, COMMAND - wykonuje z konsoli
     * każdą przypisaną komendę, podstawiając %player% pod nazwę gracza.
     */
    private void grantReward(Player player, CrateReward reward) {
        if (reward.getRewardType() == RewardType.COMMAND) {
            for (String command : reward.getCommands()) {
                if (command == null || command.isBlank()) continue;
                String parsed = command.replace("%player%", player.getName());
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
            }
        } else {
            // Co się nie zmieści w ekwipunku, ląduje na ziemi pod graczem (zamiast przepaść)
            player.getInventory().addItem(reward.getDisplayItem().clone()).values()
                    .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
        }
    }

    private void sendNoKey(Player player, Crate crate, CrateKey key) {
        messages.send(player, "crate.no-key");
    }

    private Sound safeSound(String raw) {
        return pl.dcplugins.crates.util.SoundUtil.resolve(raw, Sound.UI_BUTTON_CLICK);
    }
}
