package com.horizont.quests;

import com.horizont.quests.api.QuestAPI;
import com.horizont.quests.api.QuestEventBus;
import com.horizont.quests.command.QuestCommand;
import com.horizont.quests.command.QuestAdminCommand;
import com.horizont.quests.config.ConfigManager;
import com.horizont.quests.config.QuestLoader;
import com.horizont.quests.core.QuestManager;
import com.horizont.quests.core.PlayerQuestManager;
import com.horizont.quests.core.QuestBoardManager;
import com.horizont.quests.core.QuestFactory;
import com.horizont.quests.listener.QuestListener;
import com.horizont.quests.listener.QuestProgressListener;
import com.horizont.quests.integration.IntegrationManager;
import com.horizont.quests.listener.NPCListener;
import com.horizont.quests.listener.SignListener;
import com.horizont.quests.manager.CooldownManager;
import com.horizont.quests.manager.ConditionManager;
import com.horizont.quests.manager.ObjectiveManager;
import com.horizont.quests.manager.RewardManager;
import com.horizont.quests.npc.NPCManager;
import com.horizont.quests.util.Database;
import com.horizont.quests.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.File;
import java.util.logging.Logger;

public final class HorizontQuests extends JavaPlugin {

    private static HorizontQuests instance;
    private static final Logger log = Logger.getLogger("HorizontQuests");

    // Managers
    private ConfigManager configManager;
    private Database database;
    private QuestManager questManager;
    private PlayerQuestManager playerQuestManager;
    private QuestBoardManager boardManager;
    private QuestFactory questFactory;
    private ObjectiveManager objectiveManager;
    private RewardManager rewardManager;
    private ConditionManager conditionManager;
    private CooldownManager cooldownManager;
    private NPCManager npcManager;
    private IntegrationManager integrationManager;
    private QuestLoader questLoader;

    // API
    private QuestAPI questAPI;
    private QuestEventBus eventBus;

    @Override
    public void onEnable() {
        instance = this;
        log.info("§b§lHorizontQuests §aзагружается...");

        // 1. Initialize core systems
        saveDefaultConfig();
        saveResource("messages.yml", false);
        saveResource("config.yml", false);
        
        configManager = new ConfigManager(this);
        MessageUtil.init(this);

        // 2. Database
        File dbFile = new File(getDataFolder(), "data.db");
        database = new Database(dbFile.toPath());
        database.initTables();

        // 3. Initialize managers
        objectiveManager = new ObjectiveManager(this);
        rewardManager = new RewardManager(this);
        conditionManager = new ConditionManager(this);
        cooldownManager = new CooldownManager(this);

        questManager = new QuestManager(this);
        playerQuestManager = new PlayerQuestManager(this);
        boardManager = new QuestBoardManager(this);
        questFactory = new QuestFactory(this);
        npcManager = new NPCManager(this);
        integrationManager = new IntegrationManager(this);
        questLoader = new QuestLoader(this);

        // 4. Event bus
        eventBus = new QuestEventBus();

        // 5. Register listeners
        getServer().getPluginManager().registerEvents(new SignListener(this), this);
        getServer().getPluginManager().registerEvents(new NPCListener(this), this);
        getServer().getPluginManager().registerEvents(new QuestProgressListener(this), this);
        getServer().getPluginManager().registerEvents(new QuestListener(this), this);

        // 6. Register commands
        getCommand("quests").setExecutor(new QuestCommand(this));
        getCommand("questadmin").setExecutor(new QuestAdminCommand(this));

        // 7. Load quests from YAML packages
        questLoader.loadAllPackages();

        // 8. Initialize integrations (after quests loaded)
        integrationManager.init();

        // 9. Setup auto-save
        setupAutoSave();

        // 10. Setup board refresh
        setupBoardRefresh();

        // 11. Register PlaceholderAPI expansion
        registerPlaceholderAPI();

        log.info("§b§lHorizontQuests §aуспешно запущен! Версия 1.0.0");
    }

    @Override
    public void onDisable() {
        if (database != null) database.close();
        if (questManager != null) questManager.saveAll();
        if (playerQuestManager != null) playerQuestManager.saveAll();
        if (boardManager != null) boardManager.saveAll();
        if (cooldownManager != null) cooldownManager.saveAll();
        log.info("§b§lHorizontQuests §cостановлен.");
    }

    private void setupAutoSave() {
        int interval = configManager.getConfig().getInt("quests.auto_save_interval", 300) * 20;
        new BukkitRunnable() {
            @Override
            public void run() {
                questManager.saveAll();
                playerQuestManager.saveAll();
                boardManager.saveAll();
                cooldownManager.saveAll();
            }
        }.runTaskTimer(this, interval, interval);
    }

    private void setupBoardRefresh() {
        int interval = configManager.getConfig().getInt("gui.auto_refresh", 20) * 20;
        new BukkitRunnable() {
            @Override
            public void run() {
                boardManager.refreshAllBoards();
            }
        }.runTaskTimer(this, interval, interval);
    }

    private void registerPlaceholderAPI() {
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new com.horizont.quests.integration.PlaceholderExpansion(this).register();
            log.info("§aPlaceholderAPI интеграция зарегистрирована");
        }
    }

    // Getters
    public static HorizontQuests getInstance() { return instance; }
    public ConfigManager getConfigManager() { return configManager; }
    public Database getDatabase() { return database; }
    public QuestManager getQuestManager() { return questManager; }
    public PlayerQuestManager getPlayerQuestManager() { return playerQuestManager; }
    public QuestBoardManager getBoardManager() { return boardManager; }
    public QuestFactory getQuestFactory() { return questFactory; }
    public ObjectiveManager getObjectiveManager() { return objectiveManager; }
    public RewardManager getRewardManager() { return rewardManager; }
    public ConditionManager getConditionManager() { return conditionManager; }
    public CooldownManager getCooldownManager() { return cooldownManager; }
    public NPCManager getNPCManager() { return npcManager; }
    public IntegrationManager getIntegrationManager() { return integrationManager; }
    public QuestLoader getQuestLoader() { return questLoader; }
    public QuestAPI getQuestAPI() { return questAPI; }
    public QuestEventBus getEventBus() { return eventBus; }
}