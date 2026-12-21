package pl.dcplugins.crates.service;

import net.kyori.adventure.key.Key;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.gui.RollCanvas;
import pl.dcplugins.crates.gui.RollView;
import pl.dcplugins.crates.model.Crate;
import pl.dcplugins.crates.model.CrateReward;
import pl.dcplugins.crates.util.PluginLogger;
import pl.dcplugins.crates.util.SoundUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Animacja ROLL: pasek slotów w oknie dialogowym przewija się pod wskaźnikiem i zwalnia (ease-out), a potem
 * okno wygranej pokazuje nagrody. Nagrody są wylosowane i klucze pobrane przed startem; wydanie następuje dopiero
 * po "Odbierz", "Otwórz ponownie", Escape, upływie {@code claim-timeout-seconds}, wyjściu z serwera albo
 * wyłączeniu pluginu — gracz nigdy nie traci nagrody.
 */
public class RollService {

    private enum Stage { ROLLING, RESULT }

    /** Otwarcie w toku: wylosowane nagrody, rzędy paska i stan animacji. */
    private static final class Session {
        final Player player;
        final Crate crate;
        final List<CrateReward> winners;
        final List<List<RollCanvas.Cell>> rows = new ArrayList<>();
        final List<List<CrateReward>> rowRewards = new ArrayList<>();
        final int[] distance;
        Stage stage = Stage.ROLLING;
        int elapsed;
        int lastIndex;
        /** Pokazano już ostatnią klatkę (pasek w spoczynku, nagroda na środku wskaźnika). */
        boolean settled;
        BukkitTask task;

        Session(Player player, Crate crate, List<CrateReward> winners) {
            this.player = player;
            this.crate = crate;
            this.winners = winners;
            this.distance = new int[winners.size()];
        }
    }

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final CrateOpenService openService;
    private final RewardService rewardService;
    private final ResourcePackService packService;
    private final RollView view;
    private final PluginLogger logger;
    private final Map<UUID, Session> sessions = new HashMap<>();

    public RollService(JavaPlugin plugin, ConfigManager config, CrateOpenService openService, RewardService rewardService,
                       ResourcePackService packService, RollView view, PluginLogger logger) {
        this.plugin = plugin;
        this.config = config;
        this.openService = openService;
        this.rewardService = rewardService;
        this.packService = packService;
        this.view = view;
        this.logger = logger;
    }

    // ------------------------------------------------------------------ otwieranie

    /** Otwiera jedną skrzynkę z animacją ROLL (pobiera 1 klucz). */
    public void openSingle(Player player, Crate crate) {
        if (sessions.containsKey(player.getUniqueId())) return;
        if (!openService.consumeSingleKey(player, crate)) return;
        start(player, crate, openService.rollBatch(player, crate, 1));
    }

    /** Otwiera jedną skrzynkę z animacją ROLL bez klucza (komenda /crates open). */
    public void openFree(Player player, Crate crate) {
        if (sessions.containsKey(player.getUniqueId())) return;
        if (!openService.startFree(player, crate)) return;
        start(player, crate, openService.rollBatch(player, crate, 1));
    }

    /** Otwiera {@code requested} skrzynek naraz (tyle, ile gracz ma kluczy) — po jednym rzędzie paska na skrzynkę. */
    public void openMass(Player player, Crate crate, int requested) {
        if (sessions.containsKey(player.getUniqueId())) return;
        int amount = openService.tryConsumeKeysForMass(player, crate, requested);
        if (amount <= 0) return;
        start(player, crate, openService.rollBatch(player, crate, amount));
    }

    private void start(Player player, Crate crate, List<CrateReward> winners) {
        player.closeInventory();
        if (winners.isEmpty() || winners.stream().anyMatch(Objects::isNull) || crate.getRewards().isEmpty()) {
            // Pusta pula nagród: bez okna, ten sam komunikat i log co przy zwykłym otwieraniu
            openService.grantRewards(player, crate, winners);
            return;
        }
        Session session = new Session(player, crate, winners);
        int spin = config.getRollSpinSlots();
        int half = view.visibleSlots() / 2;
        for (int row = 0; row < winners.size(); row++) {
            List<CrateReward> rewards = new ArrayList<>();
            for (int k = -half - 1; k <= spin + half + 1; k++) {
                rewards.add(k == spin ? winners.get(row) : rewardService.randomForAnimation(crate.getRewards()));
            }
            session.rowRewards.add(rewards);
            session.rows.add(rewards.stream().map(view::cell).toList());
            // Rząd zatrzymuje się z wylosowaną nagrodą dokładnie na środku wskaźnika
            session.distance[row] = spin * RollCanvas.pitch();
        }
        sessions.put(player.getUniqueId(), session);
        logger.debug("ROLL: " + player.getName() + " otwiera " + crate.getId() + " x" + winners.size());

        int frame = config.getRollFrameTicks();
        showFrame(session);
        if (sessions.get(player.getUniqueId()) != session) return; // okno się nie pokazało, nagrody już wydane
        session.task = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            session.elapsed += frame;
            if (session.elapsed >= config.getRollDurationTicks()) {
                // Najpierw klatka końcowa (t = 1) z paskiem dokładnie na slocie, okno wygranej klatkę później
                if (session.settled) {
                    showResult(session);
                } else {
                    session.settled = true;
                    showFrame(session);
                }
            } else {
                showFrame(session);
            }
        }, frame, frame);
    }

    // ------------------------------------------------------------------ klatki

    private void showFrame(Session session) {
        double t = Math.min(1.0, session.elapsed / (double) config.getRollDurationTicks());
        double eased = 1.0 - Math.pow(1.0 - t, 3);
        int first = view.visibleSlots() / 2 + 1;

        List<RollView.Row> rows = new ArrayList<>();
        for (int row = 0; row < session.rows.size(); row++) {
            rows.add(new RollView.Row(session.rows.get(row), first, (int) Math.round(session.distance[row] * eased)));
        }
        int scroll = rows.getFirst().scroll();
        int index = Math.floorDiv(scroll + RollCanvas.pitch() / 2, RollCanvas.pitch());
        if (index != session.lastIndex) {
            session.lastIndex = index;
            playSound(session.player, config.getSoundTick(), config.getSoundTickVolume(), config.getSoundTickPitch());
        }
        // Nagroda pod wskaźnikiem w każdym rzędzie (rzędy przesuwają się równo, więc indeks jest wspólny)
        List<CrateReward> current = new ArrayList<>();
        for (List<CrateReward> rowRewards : session.rowRewards) {
            current.add(rowRewards.get(first + index));
        }
        show(session, () -> view.rolling(packService.canvas(), session.crate, session.winners.size(), rows, current));
    }

    private void showResult(Session session) {
        cancelTask(session);
        session.stage = Stage.RESULT;
        playSound(session.player, config.getSoundFinish(), config.getSoundFinishVolume(), config.getSoundFinishPitch());
        int keysLeft = openService.countKeys(session.player, session.crate);
        if (!show(session, () -> view.result(packService.canvas(), session.crate, session.winners, keysLeft))) return;
        long timeout = config.getRollClaimTimeoutSeconds() * 20L;
        session.task = plugin.getServer().getScheduler().runTaskLater(plugin, () -> claim(session, true), timeout);
    }

    // ------------------------------------------------------------------ kliknięcia

    /** Kliknięcie przycisku okna ROLL (także Escape — przycisk wyjścia). */
    public void handleClick(Player player, Key key) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null) {
            if (key.equals(RollView.SKIP) || key.equals(RollView.CLAIM)) player.closeDialog();
            return;
        }
        if (key.equals(RollView.SKIP) && session.stage == Stage.ROLLING) {
            showResult(session);
        } else if (key.equals(RollView.CLAIM) && session.stage == Stage.RESULT) {
            claim(session, true);
        } else if (key.equals(RollView.OPEN_AGAIN) && session.stage == Stage.RESULT) {
            claim(session, false);
            if (session.winners.size() == 1) {
                openSingle(player, session.crate);
            } else {
                openMass(player, session.crate, session.winners.size());
            }
            if (!sessions.containsKey(player.getUniqueId())) {
                player.closeDialog();
            }
        }
    }

    /** Gracz wychodzi z serwera: nagrody trafiają do niego od razu. */
    public void handleQuit(Player player) {
        Session session = sessions.get(player.getUniqueId());
        if (session != null) claim(session, false);
    }

    /** Wyłączenie pluginu: wszystkie nieodebrane nagrody trafiają do graczy. */
    public void shutdown() {
        for (Session session : List.copyOf(sessions.values())) {
            claim(session, true);
        }
    }

    private void claim(Session session, boolean close) {
        if (sessions.get(session.player.getUniqueId()) != session) return;
        sessions.remove(session.player.getUniqueId());
        cancelTask(session);
        openService.grantRewards(session.player, session.crate, session.winners);
        if (close) session.player.closeDialog();
    }

    /**
     * Pokazuje okno; gdy się nie da (błąd budowania okna), kończy otwieranie i od razu wydaje nagrody —
     * klucz jest już pobrany, więc gracz nie może zostać bez nagrody ani z zablokowanym otwieraniem.
     */
    private boolean show(Session session, java.util.function.Supplier<io.papermc.paper.dialog.Dialog> dialog) {
        try {
            session.player.showDialog(dialog.get());
            return true;
        } catch (RuntimeException e) {
            logger.warn("Nie udało się pokazać okna ROLL graczowi " + session.player.getName()
                    + " (skrzynka " + session.crate.getId() + "), nagrody wydane od razu: " + e);
            claim(session, true);
            return false;
        }
    }

    private static void cancelTask(Session session) {
        if (session.task != null) {
            session.task.cancel();
            session.task = null;
        }
    }

    private static void playSound(Player player, String raw, double volume, double pitch) {
        Sound sound = SoundUtil.resolve(raw, null);
        if (sound != null) player.playSound(player, sound, (float) volume, (float) pitch);
    }
}
