package pl.dcplugins;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import pl.dcplugins.crates.command.CratesBasicCommand;
import pl.dcplugins.crates.command.CratesCommand;
import pl.dcplugins.crates.config.CommandSettings;
import pl.dcplugins.crates.config.ConfigManager;
import pl.dcplugins.crates.config.CratesConfig;
import pl.dcplugins.crates.config.GuiConfig;
import pl.dcplugins.crates.config.IconsConfig;
import pl.dcplugins.crates.config.KeysConfig;
import pl.dcplugins.crates.config.MessagesManager;
import pl.dcplugins.crates.config.RaritiesConfig;
import pl.dcplugins.crates.config.RollMenuConfig;
import pl.dcplugins.crates.gui.RollView;
import pl.dcplugins.crates.listener.RollListener;
import pl.dcplugins.crates.service.NumberFormatter;
import pl.dcplugins.crates.service.ResourcePackService;
import pl.dcplugins.crates.service.RollService;
import pl.dcplugins.crates.service.InputRequestService;
import pl.dcplugins.crates.service.HologramManager;
import pl.dcplugins.crates.integration.ModelEngineHook;
import pl.dcplugins.crates.integration.NexoHook;
import pl.dcplugins.crates.integration.NexoTextureReader;
import pl.dcplugins.crates.integration.PlaceholderApiHook;
import pl.dcplugins.crates.model.CrateLocation;
import pl.dcplugins.crates.service.CrateModelManager;
import pl.dcplugins.crates.service.CrateNexoModelManager;
import pl.dcplugins.crates.service.CrateEffectsManager;
import pl.dcplugins.crates.listener.BlockInteractListener;
import pl.dcplugins.crates.listener.InventoryListener;
import pl.dcplugins.crates.service.CrateOpenService;
import pl.dcplugins.crates.service.CrateService;
import pl.dcplugins.crates.service.KeyService;
import pl.dcplugins.crates.service.OpenLimitService;
import pl.dcplugins.crates.service.RewardPresentationService;
import pl.dcplugins.crates.service.RewardService;
import pl.dcplugins.crates.model.CrateLocationRepository;
import pl.dcplugins.crates.model.DatabaseManager;
import pl.dcplugins.crates.model.VirtualKeyRepository;
import pl.dcplugins.crates.util.Keys;
import pl.dcplugins.crates.util.PluginLogger;

public class Main extends JavaPlugin {

    /** Linia wykrytej integracji w konsoli (komunikat konsoli - celowo w Javie, nie w messages.yml). */
    private static final String DETECTED_FORMAT =
            "<#FFAC27>Detected<dark_gray>:</dark_gray> <color:#05fa11><plugin> <dark_gray>(</dark_gray><white><version><dark_gray>)</dark_gray>";

    private ConfigManager configManager;
    private CommandSettings commandSettings;
    private MessagesManager messagesManager;
    private GuiConfig guiConfig;
    private CratesConfig cratesConfig;
    private KeysConfig keysConfig;
    private RaritiesConfig raritiesConfig;
    private DatabaseManager databaseManager;
    private CrateService crateService;
    private HologramManager hologramManager;
    private CrateModelManager crateModelManager;
    private CrateNexoModelManager nexoModelManager;
    private CrateEffectsManager effectsManager;
    private PluginLogger pluginLogger;
    private IconsConfig iconsConfig;
    private RollMenuConfig rollMenuConfig;
    private ResourcePackService resourcePackService;
    private RollService rollService;

    @Override
    public void onEnable() {
        getDataFolder().mkdirs();

        this.pluginLogger = new PluginLogger(getLogger(), getComponentLogger());
        PlaceholderApiHook placeholderApiHook = new PlaceholderApiHook();
        ModelEngineHook modelEngineHook = new ModelEngineHook(this, pluginLogger);
        NexoHook nexoHook = new NexoHook();

        this.configManager = new ConfigManager(this);
        this.commandSettings = new CommandSettings(this, configManager);
        this.messagesManager = new MessagesManager(this, placeholderApiHook);
        this.guiConfig = new GuiConfig(this);
        this.cratesConfig = new CratesConfig(this);
        this.keysConfig = new KeysConfig(this);
        this.raritiesConfig = new RaritiesConfig(this);
        this.iconsConfig = new IconsConfig(this);
        this.rollMenuConfig = new RollMenuConfig(this);

        loadConfigs();
        applyLogLevels();

        this.databaseManager = new DatabaseManager(this, pluginLogger, configManager.getDatabaseFile());
        databaseManager.connect();
        CrateLocationRepository locationRepository = new CrateLocationRepository(databaseManager, pluginLogger);
        VirtualKeyRepository virtualKeyRepository = new VirtualKeyRepository(databaseManager, pluginLogger);

        Keys keys = new Keys(this);
        KeyService keyService = new KeyService(keysConfig, keys, virtualKeyRepository, nexoHook,
                configManager, cratesConfig);
        RewardService rewardService = new RewardService();
        RewardPresentationService presentationService = new RewardPresentationService(raritiesConfig, messagesManager);
        OpenLimitService openLimitService = new OpenLimitService();
        NumberFormatter numberFormatter = new NumberFormatter(configManager);
        CrateOpenService crateOpenService = new CrateOpenService(this, configManager, messagesManager, keyService,
                rewardService, presentationService, raritiesConfig, openLimitService, numberFormatter, pluginLogger);
        this.crateService = new CrateService(cratesConfig, locationRepository);
        crateService.loadLocations();

        this.hologramManager = new HologramManager(this, configManager, messagesManager, crateService, placeholderApiHook);
        this.crateModelManager = new CrateModelManager(configManager, crateService, modelEngineHook, pluginLogger);
        this.nexoModelManager = new CrateNexoModelManager(this, configManager, crateService, nexoHook);
        this.effectsManager = new CrateEffectsManager(this, configManager, crateService, presentationService,
                crateOpenService);
        InputRequestService inputRequestService = new InputRequestService(this, messagesManager, configManager);

        // Animacja ROLL: paczka zasobów (budowana od razu, żeby okno miało atlasy) i okna dialogowe
        this.resourcePackService = new ResourcePackService(this, configManager, iconsConfig, rollMenuConfig,
                new NexoTextureReader(getDataFolder().getParentFile()), pluginLogger);
        resourcePackService.buildOnStartup();
        RollView rollView = new RollView(rollMenuConfig, raritiesConfig, numberFormatter, keyService);
        this.rollService = new RollService(this, configManager, crateOpenService, rewardService, resourcePackService,
                rollView, pluginLogger);

        BlockInteractListener blockInteractListener = new BlockInteractListener(this, guiConfig, configManager,
                messagesManager, crateService, keyService, crateOpenService, rewardService, presentationService, keys,
                rollService, crateModelManager);
        Bukkit.getPluginManager().registerEvents(blockInteractListener, this);
        // Modele ModelEngine: odświeżane po każdym (prze)ładowaniu modeli, a klik w hitbox działa jak klik w blok
        modelEngineHook.listen(this::respawnModels, (player, locationKey) -> {
            CrateLocation location = crateService.getLocation(locationKey);
            org.bukkit.Location block = location == null ? null : crateService.toBukkitLocation(location);
            if (block != null && configManager.getModelEngineSettings().clickOpens()) {
                blockInteractListener.handleCrateClick(player, block.getBlock());
            }
        });
        Bukkit.getPluginManager().registerEvents(new RollListener(this, rollService), this);

        CratesCommand cratesCommand = new CratesCommand(
                configManager, commandSettings, messagesManager, guiConfig, crateService, keyService, keysConfig,
                raritiesConfig, presentationService, hologramManager, crateModelManager, nexoModelManager, effectsManager,
                inputRequestService, keys,
                resourcePackService,
                this::reloadAll
        );
        registerCommand(cratesCommand);
        Bukkit.getPluginManager().registerEvents(new InventoryListener(cratesCommand::openMainMenu), this);

        // 1 tick po starcie: światy i wszystkie pluginy (np. PlaceholderAPI) są już załadowane
        Bukkit.getScheduler().runTask(this, () -> {
            hologramManager.spawnAll();
            hologramManager.startAutoRefresh();
            crateModelManager.spawnAll();
            nexoModelManager.start();
            effectsManager.start();
            logDetectedIntegrations(placeholderApiHook, modelEngineHook, nexoHook);
        });
    }

    @Override
    public void onDisable() {
        if (rollService != null) {
            rollService.shutdown();
        }
        if (crateModelManager != null) {
            crateModelManager.removeAll();
        }
        if (nexoModelManager != null) {
            nexoModelManager.stop();
        }
        if (effectsManager != null) {
            effectsManager.stop();
        }
        if (hologramManager != null) {
            hologramManager.stopAutoRefresh();
            hologramManager.removeAll();
        }
        if (databaseManager != null) {
            databaseManager.close();
        }
    }

    private void loadConfigs() {
        configManager.load();
        commandSettings.load();
        messagesManager.load();
        guiConfig.load();
        cratesConfig.load();
        keysConfig.load();
        raritiesConfig.load();
        iconsConfig.load();
        rollMenuConfig.load();
    }

    private void applyLogLevels() {
        pluginLogger.setLevels(configManager.isLogInfo(), configManager.isLogDebug(), configManager.isLogWarn());
    }

    private void reloadAll() {
        loadConfigs();
        applyLogLevels();
        crateService.loadLocations();
        hologramManager.removeAll();
        hologramManager.spawnAll();
        hologramManager.startAutoRefresh();
        respawnModels();
        nexoModelManager.start();
        effectsManager.start();
        resourcePackService.rebuild();
    }

    private void respawnModels() {
        crateModelManager.removeAll();
        crateModelManager.spawnAll();
    }

    private void registerCommand(CratesCommand cratesCommand) {
        CratesBasicCommand basicCommand = new CratesBasicCommand(cratesCommand, commandSettings.getName());
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            Commands registrar = event.registrar();
            registrar.register(commandSettings.getName(), commandSettings.getDescription(),
                    commandSettings.getAliases(), basicCommand);
        });
    }

    /**
     * Loguje (INFO, ukrywane przez logging.info: false) każdą integrację, z której plugin
     * faktycznie korzysta - opcjonalną tylko, gdy jest zainstalowana i jej hook działa.
     */
    private void logDetectedIntegrations(PlaceholderApiHook placeholderApiHook, ModelEngineHook modelEngineHook,
                                         NexoHook nexoHook) {
        if (placeholderApiHook.available()) {
            logDetected(Bukkit.getPluginManager().getPlugin("PlaceholderAPI"));
        }
        if (modelEngineHook.available()) {
            logDetected(Bukkit.getPluginManager().getPlugin("ModelEngine"));
        }
        if (nexoHook.available()) {
            logDetected(Bukkit.getPluginManager().getPlugin(NexoHook.PLUGIN_NAME));
        }
    }

    private void logDetected(Plugin plugin) {
        if (plugin == null) {
            return;
        }
        pluginLogger.info(MiniMessage.miniMessage().deserialize(DETECTED_FORMAT,
                Placeholder.unparsed("plugin", plugin.getName()),
                Placeholder.unparsed("version", plugin.getPluginMeta().getVersion())));
    }
}
