package pl.dcplugins.crates.config;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;

public class ConfigManager {

    private static final int CURRENT_VERSION = 8;
    private static final String OPENING_MENU = "menus/opening.yml";

    private final JavaPlugin plugin;
    private final File file;
    private FileConfiguration config;

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "config.yml");
    }

    public void load() {
        if (!file.exists()) {
            plugin.saveResource("config.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration(file);
        migrate();
    }

    public void reload() {
        load();
    }

    private void migrate() {
        boolean changed = false;
        if (config.getInt("version", 0) < 2) {
            migrateToV2();
            changed = true;
        }
        if (config.getInt("version", 0) < 4) {
            // v4: animacja WORLD to płynna taśma - odstępy między przełączeniami zastąpione przez duration-ticks
            config.set("animation.world.start-interval-ticks", null);
            config.set("animation.world.max-interval-ticks", null);
            changed = true;
        }
        if (config.getInt("version", 0) < 5) {
            moveRouletteSlotsToMenu();
            changed = true;
        }
        if (config.getInt("version", 0) < 6) {
            // v6: modele Nexo rysowane jak meble Nexo (NONE) - FIXED kładł modele mebli na plecach
            if ("FIXED".equalsIgnoreCase(config.getString("nexo-model.display-transform"))) {
                config.set("nexo-model.display-transform", "NONE");
            }
            changed = true;
        }
        changed |= YamlUpdater.addMissing(plugin, "config.yml", config);
        if (config.getInt("version", 0) < CURRENT_VERSION) {
            config.set("version", CURRENT_VERSION);
            changed = true;
        }
        if (changed) {
            save();
        }
    }

    /**
     * v1 -> v2: "log-level" zamieniony na sekcję "logging", ustawienia hologramu przemianowane
     * na standardowe klucze TextDisplay. Sekcję "command" przenosi do command-settings.yml
     * {@link CommandSettings}.
     */
    private void migrateToV2() {
        String logLevel = config.getString("log-level");
        if (logLevel != null) {
            config.set("logging.info", !logLevel.equalsIgnoreCase("WARN"));
            config.set("logging.debug", logLevel.equalsIgnoreCase("DEBUG"));
            config.set("logging.warn", true);
            config.set("log-level", null);
        }
        moveKey("hologram.line-offset-y", "hologram.offset.y");
        moveKey("hologram.refresh-interval-ticks", "hologram.update-interval-ticks");
    }

    /**
     * v4 -> v5: animacja GUI kręci się w osobnym menu (menus/opening.yml), nie w podglądzie skrzynki.
     * Sloty ruletki ustawione przez admina w config.yml trafiają do tego menu (o ile plik jeszcze
     * nie istnieje), a rozmiar menu rośnie tak, żeby się w nim zmieściły. Stare klucze znikają.
     */
    private void moveRouletteSlotsToMenu() {
        String slotsKey = "animation.roulette-slots";
        String finalKey = "animation.final-slot";
        if (!config.contains(slotsKey) && !config.contains(finalKey)) return;
        File menuFile = new File(plugin.getDataFolder(), OPENING_MENU);
        if (!menuFile.exists()) {
            plugin.saveResource(OPENING_MENU, false);
            YamlConfiguration menu = YamlConfiguration.loadConfiguration(menuFile);
            java.util.List<Integer> slots = config.contains(slotsKey)
                    ? config.getIntegerList(slotsKey) : menu.getIntegerList("roulette-slots");
            int finalSlot = config.getInt(finalKey, menu.getInt("final-slot", 13));
            menu.set("roulette-slots", slots);
            menu.set("final-slot", finalSlot);
            int highest = Math.max(finalSlot, slots.stream().mapToInt(Integer::intValue).max().orElse(0));
            int neededSize = Math.min(54, (highest / 9 + 1) * 9);
            if (menu.getInt("size", 27) < neededSize) menu.set("size", neededSize);
            try {
                menu.save(menuFile);
            } catch (IOException e) {
                plugin.getLogger().warning("Nie udało się zapisać " + OPENING_MENU + ": " + e.getMessage());
            }
        }
        config.set(slotsKey, null);
        config.set(finalKey, null);
    }

    private void moveKey(String from, String to) {
        if (config.contains(from) && !config.contains(to)) {
            config.set(to, config.get(from));
        }
        config.set(from, null);
    }

    public void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udało się zapisać config.yml: " + e.getMessage());
        }
    }

    public FileConfiguration raw() {
        return config;
    }

    public boolean isLogInfo() {
        return config.getBoolean("logging.info", true);
    }

    public boolean isLogDebug() {
        return config.getBoolean("logging.debug", false);
    }

    public boolean isLogWarn() {
        return config.getBoolean("logging.warn", true);
    }

    public String getDatabaseFile() {
        return config.getString("database.file", "data.db");
    }

    public int getBlockBindRange() {
        return config.getInt("crate.block-bind-range", 6);
    }

    public double getKnockbackHorizontalStrength() {
        return config.getDouble("crate.knockback-horizontal-strength", 0.6);
    }

    public double getKnockbackVerticalStrength() {
        return config.getDouble("crate.knockback-vertical-strength", 0.3);
    }

    public boolean isRarityWeightsEnabledByDefault() {
        return config.getBoolean("rewards.rarity-weights-enabled", false);
    }

    public pl.dcplugins.crates.model.AnimationType getDefaultAnimationType() {
        pl.dcplugins.crates.model.AnimationType type = pl.dcplugins.crates.model.AnimationType.fromString(config.getString("animation.type", "GUI"));
        return type == null ? pl.dcplugins.crates.model.AnimationType.GUI : type;
    }

    public int getAnimationDurationTicks() {
        return config.getInt("animation.duration-ticks", 60);
    }

    public int getAnimationIntervalTicks() {
        return config.getInt("animation.interval-ticks", 2);
    }

    public String getSoundTick() {
        return config.getString("animation.sound-tick", "UI_BUTTON_CLICK");
    }

    public double getSoundTickVolume() {
        return config.getDouble("animation.sound-tick-volume", 0.6);
    }

    public double getSoundTickPitch() {
        return config.getDouble("animation.sound-tick-pitch", 1.0);
    }

    public String getSoundFinish() {
        return config.getString("animation.sound-finish", "ENTITY_PLAYER_LEVELUP");
    }

    public double getSoundFinishVolume() {
        return config.getDouble("animation.sound-finish-volume", 1.0);
    }

    public double getSoundFinishPitch() {
        return config.getDouble("animation.sound-finish-pitch", 1.0);
    }

    public int getWorldAnimationItemCount() {
        return config.getInt("animation.world.item-count", 5);
    }

    public double getWorldAnimationMaxWidth() {
        return config.getDouble("animation.world.max-width", 1.0);
    }

    public double getWorldAnimationHeightOffset() {
        return config.getDouble("animation.world.height-offset", 1.6);
    }

    public double getWorldAnimationForwardOffset() {
        return config.getDouble("animation.world.forward-offset", 0.0);
    }

    public double getWorldAnimationSideOffset() {
        return config.getDouble("animation.world.side-offset", 0.0);
    }

    public int getWorldAnimationSteps() {
        return config.getInt("animation.world.steps", 24);
    }

    /** Czas przesuwania taśmy w animacji WORLD (ticki). */
    public int getWorldAnimationDurationTicks() {
        return config.getInt("animation.world.duration-ticks", 80);
    }

    /** Co ile ticków przedmioty ruletki WORLD zmieniają położenie (1 = najpłynniej). */
    public int getWorldAnimationFrameTicks() {
        return config.getInt("animation.world.frame-ticks", 1);
    }

    /** Ile ticków zapasu ma wygładzanie ruchu ponad frame-ticks (chroni przed drganiami przy nierównych pakietach). */
    public int getWorldAnimationSmoothingTicks() {
        return config.getInt("animation.world.smoothing-ticks", 2);
    }

    public double getWorldAnimationScaleNormal() {
        return config.getDouble("animation.world.scale-normal", 0.6);
    }

    public double getWorldAnimationScaleFinal() {
        return config.getDouble("animation.world.scale-final", 1.1);
    }

    public int getWorldAnimationScaleInterpolationTicks() {
        return config.getInt("animation.world.scale-interpolation-ticks", 10);
    }

    public boolean isWorldAnimationGlowEnabled() {
        return config.getBoolean("animation.world.glow", true);
    }

    public String getWorldAnimationGlowColor() {
        return config.getString("animation.world.glow-color", "#FFAC27");
    }

    public boolean isWorldAnimationParticlesEnabled() {
        return config.getBoolean("animation.world.particles", true);
    }

    public String getWorldAnimationParticle() {
        return config.getString("animation.world.particle", "HAPPY_VILLAGER");
    }

    public int getWorldAnimationParticleCount() {
        return config.getInt("animation.world.particle-count", 25);
    }

    public double getWorldAnimationParticleOffsetX() {
        return config.getDouble("animation.world.particle-offset-x", 0.25);
    }

    public double getWorldAnimationParticleOffsetY() {
        return config.getDouble("animation.world.particle-offset-y", 0.25);
    }

    public double getWorldAnimationParticleOffsetZ() {
        return config.getDouble("animation.world.particle-offset-z", 0.25);
    }

    public double getWorldAnimationParticleSpeed() {
        return config.getDouble("animation.world.particle-speed", 0.01);
    }

    public double getWorldAnimationSoundFinishVolume() {
        return config.getDouble("animation.world.sound-finish-volume", 1.0);
    }

    public double getWorldAnimationSoundFinishPitch() {
        return config.getDouble("animation.world.sound-finish-pitch", 1.0);
    }

    public int getWorldAnimationDespawnDelayTicks() {
        return config.getInt("animation.world.despawn-delay-ticks", 30);
    }

    public int getMassOpenMaxAmount() {
        // Twardy limit 5 wynika z fizycznego rozmiaru inventory (max 6 rzędów w Minecrafcie,
        // jeden zawsze zarezerwowany na rząd-znacznik kolumny docelowej) - nie da się tego
        // bezpiecznie zwiększyć bez zmiany samej mechaniki GUI.
        return Math.min(5, config.getInt("mass-open.max-amount", 5));
    }

    public boolean isMassOpenConfirmEnabled() {
        return config.getBoolean("mass-open.confirm-enabled", true);
    }

    public boolean isQuickOpenEnabled() {
        return config.getBoolean("quick-open.enabled", true);
    }

    /** Najwięcej skrzynek otwieranych naraz przez SHIFT + PPM; 0 = bez limitu (wszystkie klucze). */
    /** Najmniej wolnych slotów ekwipunku potrzebnych do otwarcia skrzynki (0 = bez sprawdzania). */
    public int getMinFreeSlots() {
        return Math.max(0, config.getInt("crate.min-free-slots", 1));
    }

    public int getQuickOpenMaxAmount() {
        return Math.max(0, config.getInt("quick-open.max-amount", 0));
    }

    /** Szerokość pola tekstowego okna wprowadzania wartości (1-1024 px). */
    public int getInputDialogWidth() {
        return Math.clamp(config.getInt("input-dialog.width", 300), 1, 1024);
    }

    public int getInputDialogMaxLength() {
        return Math.max(1, config.getInt("input-dialog.max-length", 256));
    }

    /** Przyciski opcji w jednym rzędzie okna wyboru. */
    public int getInputDialogChoiceColumns() {
        return Math.max(1, config.getInt("input-dialog.choice-columns", 2));
    }

    /** Szerokość przycisku opcji w oknie wyboru (1-1024 px). */
    public int getInputDialogChoiceButtonWidth() {
        return Math.clamp(config.getInt("input-dialog.choice-button-width", 150), 1, 1024);
    }

    public int getInputDialogLifetimeMinutes() {
        return Math.max(1, config.getInt("input-dialog.lifetime-minutes", 10));
    }

    public double getMassOpenSoundTickVolume() {
        return config.getDouble("mass-open.sound-tick-volume", 0.5);
    }

    public double getMassOpenSoundTickPitch() {
        return config.getDouble("mass-open.sound-tick-pitch", 1.0);
    }

    /** Wszystkie opcje wyglądu hologramu (TextDisplay) z sekcji "hologram". */
    public HologramSettings getHologramSettings() {
        return HologramSettings.from(config.getConfigurationSection("hologram"));
    }

    /** Efekty skrzyń (sekcja "effects"): cząsteczki i krążące nagrody. */
    public EffectsSettings getEffectsSettings() {
        return EffectsSettings.from(config.getConfigurationSection("effects"));
    }

    /** Szablon nazwy klucza (key-template.name) dla kluczy bez własnej nazwy. */
    public String getKeyTemplateName() {
        return config.getString("key-template.name", "<crate_name>");
    }

    /** Szablon lore klucza (key-template.lore) dla kluczy bez własnego lore. */
    public java.util.List<String> getKeyTemplateLore() {
        return config.getStringList("key-template.lore");
    }

    /** Modele Nexo na skrzynkach (sekcja "nexo-model"). */
    public NexoModelSettings getNexoModelSettings() {
        return NexoModelSettings.from(config.getConfigurationSection("nexo-model"));
    }

    /** Modele ModelEngine na skrzynkach (sekcja "modelengine"). */
    public ModelEngineSettings getModelEngineSettings() {
        return ModelEngineSettings.from(config.getConfigurationSection("modelengine"));
    }

    // ------------------------------------------------------------------ animacja ROLL

    public int getRollDurationTicks() {
        return Math.max(1, config.getInt("animation.roll.duration-ticks", 100));
    }

    public int getRollFrameTicks() {
        return Math.max(1, config.getInt("animation.roll.frame-interval-ticks", 1));
    }

    public int getRollSpinSlots() {
        return Math.max(1, config.getInt("animation.roll.spin-slots", 45));
    }

    public int getRollClaimTimeoutSeconds() {
        return Math.max(1, config.getInt("animation.roll.claim-timeout-seconds", 60));
    }

    // ------------------------------------------------------------------ liczby i paczka zasobów

    public NumberFormatSettings getNumberFormatSettings() {
        String locale = config.getString("number-formatting.short", "en_US");
        return new NumberFormatSettings(
                config.getInt("number-formatting.mode", NumberFormatSettings.MODE_SHORT),
                config.getString("number-formatting.formatted", "#,###.##"),
                java.util.Locale.forLanguageTag(locale.replace('_', '-')),
                config.getString("number-formatting.currency-symbol", "⛃"));
    }

    public PackSettings getPackSettings() {
        String zipName = config.getString("resource-pack.zip-file-name", "dccrates-pack.zip").trim();
        if (!zipName.toLowerCase(java.util.Locale.ROOT).endsWith(".zip")) {
            zipName += ".zip";
        }
        return new PackSettings(
                config.getString("resource-pack.description", "dcCrates"),
                config.getInt("resource-pack.min-format", 75),
                config.getInt("resource-pack.max-format", 999),
                config.getString("resource-pack.namespace", "dccrates").trim().toLowerCase(java.util.Locale.ROOT),
                config.getBoolean("resource-pack.build-on-start", true),
                config.getString("resource-pack.zip-folder", "plugins/dcCrates/generated-pack").trim(),
                zipName,
                config.getBoolean("resource-pack.hide-warning-button", true),
                config.getBoolean("resource-pack.clone-on-build.use", true),
                config.getString("resource-pack.clone-on-build.path", "").trim());
    }

    /** Godzina resetu cooldownów DAILY (zły zapis = północ). */
    public java.time.LocalTime getDailyResetTime() {
        try {
            return java.time.LocalTime.parse(config.getString("cooldowns.daily-reset-time", "00:00").trim());
        } catch (java.time.format.DateTimeParseException e) {
            return java.time.LocalTime.MIDNIGHT;
        }
    }

    /** Strefa czasowa resetu DAILY; pusta lub błędna = strefa serwera. */
    public java.time.ZoneId getCooldownZone() {
        String raw = config.getString("cooldowns.timezone", "").trim();
        if (raw.isEmpty()) return java.time.ZoneId.systemDefault();
        try {
            return java.time.ZoneId.of(raw);
        } catch (java.time.DateTimeException e) {
            return java.time.ZoneId.systemDefault();
        }
    }

    /** Odstęp (ms) między kliknięciami tej samej skrzynki przez gracza; 0 = bez blokady. */
    public long getInteractCooldownMillis() {
        return Math.max(0, config.getLong("crate.interact-cooldown-ms", 500));
    }

    public boolean isHistoryConsole() {
        return config.getBoolean("history.console", false);
    }

    public boolean isHistoryFile() {
        return config.getBoolean("history.file", true);
    }

    public String getHistoryFileName() {
        return config.getString("history.file-name", "history.log");
    }

    public String getHistoryDateFormat() {
        return config.getString("history.date-format", "yyyy-MM-dd HH:mm:ss");
    }

    /** Odbieranie nieodebranych kluczy automatycznie po wejściu na serwer. */
    public boolean isKeysAutoRedeemOnJoin() {
        return config.getBoolean("keys.auto-redeem-on-join", true);
    }

    /** Opóźnienie (ticki) odbioru kluczy po wejściu na serwer. */
    public int getKeysRedeemDelayTicks() {
        return Math.max(1, config.getInt("keys.redeem-delay-ticks", 40));
    }

    /** Sposób wyświetlania hologramów: auto (pakiety, gdy jest PacketEvents), packet albo entity. */
    public String getHologramMode() {
        return config.getString("hologram.mode", "auto").trim().toLowerCase(java.util.Locale.ROOT);
    }

    /** Wygląd nazw nad nagrodami w animacji WORLD ({@code animation.world.names}). */
    public HologramSettings getWorldNameSettings() {
        return HologramSettings.from(config.getConfigurationSection("animation.world.names"));
    }
}
