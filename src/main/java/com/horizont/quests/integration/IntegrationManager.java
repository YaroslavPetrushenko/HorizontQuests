package com.horizont.quests.integration;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.integration.mods.*;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.lang.reflect.Method;
import java.util.logging.Logger;

public class IntegrationManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.IntegrationManager");

    // Plugin hooks - using reflection
    private Object economy; // Vault Economy
    private Object luckPerms; // LuckPerms API
    private Plugin placeholderAPI;
    private Plugin deluxeMenus;
    private Plugin citizens;
    private Plugin sentinel;
    private Plugin towny;
    private Plugin townyConquest;
    private Plugin essentials;
    private Plugin dynmap;
    private Plugin protocolLib;
    private Plugin worldEdit;
    private Plugin worldGuard;

    // Mod integrations
    private CreateIntegration createIntegration;
    private AeronauticsIntegration aeronauticsIntegration;
    private SableIntegration sableIntegration;
    private TectonicIntegration tectonicIntegration;
    private ColdSweatIntegration coldSweatIntegration;
    private FrozzifyIntegration frozzifyIntegration;
    private PrimalWinterIntegration primalWinterIntegration;
    private FrameworkIntegration frameworkIntegration;

    public IntegrationManager(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    public void init() {
        initPluginHooks();
        initModIntegrations();
        log.info("§aВсе интеграции инициализированы");
    }

    private void initPluginHooks() {
        // Vault Economy - via ServicesManager
        try {
            Class<?> vaultEconomyClass = Class.forName("net.milkbowl.vault.economy.Economy");
            RegisteredServiceProvider<?> rsp = Bukkit.getServicesManager().getRegistration(vaultEconomyClass);
            if (rsp != null) {
                economy = rsp.getProvider();
                log.info("§aVault Economy подключён через reflection");
            }
        } catch (Exception e) {
            log.info("Vault не найден: " + e.getMessage());
        }

        // LuckPerms - via provider
        try {
            Class<?> luckPermsProviderClass = Class.forName("me.lucko.luckperms.LuckPermsProvider");
            Method getMethod = luckPermsProviderClass.getMethod("get");
            luckPerms = getMethod.invoke(null);
            log.info("§aLuckPerms подключён через reflection");
        } catch (Exception e) {
            log.info("LuckPerms не найден: " + e.getMessage());
        }

        // PlaceholderAPI
        placeholderAPI = Bukkit.getPluginManager().getPlugin("PlaceholderAPI");
        if (placeholderAPI != null && placeholderAPI.isEnabled()) {
            log.info("§aPlaceholderAPI подключён");
        }

        // DeluxeMenus
        deluxeMenus = Bukkit.getPluginManager().getPlugin("DeluxeMenus");
        if (deluxeMenus != null && deluxeMenus.isEnabled()) {
            log.info("§aDeluxeMenus подключён");
        }

        // Citizens
        citizens = Bukkit.getPluginManager().getPlugin("Citizens");
        if (citizens != null && citizens.isEnabled()) {
            log.info("§aCitizens подключён");
        }

        // Sentinel
        sentinel = Bukkit.getPluginManager().getPlugin("Sentinel");
        if (sentinel != null && sentinel.isEnabled()) {
            log.info("§aSentinel подключён");
        }

        // Towny
        towny = Bukkit.getPluginManager().getPlugin("Towny");
        if (towny != null && towny.isEnabled()) {
            log.info("§aTowny подключён");
        }

        // TownyConquest
        townyConquest = Bukkit.getPluginManager().getPlugin("TownyConquest");
        if (townyConquest != null && townyConquest.isEnabled()) {
            log.info("§aTownyConquest подключён");
        }

        // EssentialsX
        essentials = Bukkit.getPluginManager().getPlugin("EssentialsX");
        if (essentials != null && essentials.isEnabled()) {
            log.info("§aEssentialsX подключён");
        }

        // Dynmap
        dynmap = Bukkit.getPluginManager().getPlugin("dynmap");
        if (dynmap != null && dynmap.isEnabled()) {
            log.info("§aDynmap подключён");
        }

        // ProtocolLib
        protocolLib = Bukkit.getPluginManager().getPlugin("ProtocolLib");
        if (protocolLib != null && protocolLib.isEnabled()) {
            log.info("§aProtocolLib подключён");
        }

        // WorldEdit
        worldEdit = Bukkit.getPluginManager().getPlugin("WorldEdit");
        if (worldEdit != null && worldEdit.isEnabled()) {
            log.info("§aWorldEdit подключён");
        }

        // WorldGuard
        worldGuard = Bukkit.getPluginManager().getPlugin("WorldGuard");
        if (worldGuard != null && worldGuard.isEnabled()) {
            log.info("§aWorldGuard подключён");
        }
    }

    private void initModIntegrations() {
        // Create
        createIntegration = new CreateIntegration(plugin);
        if (createIntegration.isAvailable()) {
            createIntegration.init();
            log.info("§aCreate интеграция активна");
        }

        // Create Aeronautics
        aeronauticsIntegration = new AeronauticsIntegration(plugin);
        if (aeronauticsIntegration.isAvailable()) {
            aeronauticsIntegration.init();
            log.info("§aAeronautics интеграция активна");
        }

        // Sable
        sableIntegration = new SableIntegration(plugin);
        if (sableIntegration.isAvailable()) {
            sableIntegration.init();
            log.info("§aSable интеграция активна");
        }

        // Tectonic
        tectonicIntegration = new TectonicIntegration(plugin);
        if (tectonicIntegration.isAvailable()) {
            tectonicIntegration.init();
            log.info("§aTectonic интеграция активна");
        }

        // Cold Sweat
        coldSweatIntegration = new ColdSweatIntegration(plugin);
        if (coldSweatIntegration.isAvailable()) {
            coldSweatIntegration.init();
            log.info("§aCold Sweat интеграция активна");
        }

        // Frozzify
        frozzifyIntegration = new FrozzifyIntegration(plugin);
        if (frozzifyIntegration.isAvailable()) {
            frozzifyIntegration.init();
            log.info("§aFrozzify интеграция активна");
        }

        // Primal Winter
        primalWinterIntegration = new PrimalWinterIntegration(plugin);
        if (primalWinterIntegration.isAvailable()) {
            primalWinterIntegration.init();
            log.info("§aPrimal Winter интеграция активна");
        }

        // Framework
        frameworkIntegration = new FrameworkIntegration(plugin);
        if (frameworkIntegration.isAvailable()) {
            frameworkIntegration.init();
            log.info("§aFramework интеграция активна");
        }
    }

    // Getters for reflection-based hooks
    public Object getEconomy() { return economy; }
    public Object getLuckPerms() { return luckPerms; }
    public Plugin getPlaceholderAPI() { return placeholderAPI; }
    public Plugin getDeluxeMenus() { return deluxeMenus; }
    public Plugin getCitizens() { return citizens; }
    public Plugin getSentinel() { return sentinel; }
    public Plugin getTowny() { return towny; }
    public Plugin getTownyConquest() { return townyConquest; }
    public Plugin getEssentials() { return essentials; }
    public Plugin getDynmap() { return dynmap; }
    public Plugin getProtocolLib() { return protocolLib; }
    public Plugin getWorldEdit() { return worldEdit; }
    public Plugin getWorldGuard() { return worldGuard; }

    // Mod integrations
    public CreateIntegration getCreate() { return createIntegration; }
    public AeronauticsIntegration getAeronautics() { return aeronauticsIntegration; }
    public SableIntegration getSable() { return sableIntegration; }
    public TectonicIntegration getTectonic() { return tectonicIntegration; }
    public ColdSweatIntegration getColdSweat() { return coldSweatIntegration; }
    public FrozzifyIntegration getFrozzify() { return frozzifyIntegration; }
    public PrimalWinterIntegration getPrimalWinter() { return primalWinterIntegration; }
    public FrameworkIntegration getFramework() { return frameworkIntegration; }

    public boolean hasVault() { return economy != null; }
    public boolean hasLuckPerms() { return luckPerms != null; }
    public boolean hasPlaceholderAPI() { return placeholderAPI != null && placeholderAPI.isEnabled(); }
    public boolean hasDeluxeMenus() { return deluxeMenus != null && deluxeMenus.isEnabled(); }
    public boolean hasCitizens() { return citizens != null && citizens.isEnabled(); }
    public boolean hasSentinel() { return sentinel != null && sentinel.isEnabled(); }
    public boolean hasTowny() { return towny != null && towny.isEnabled(); }
    public boolean hasTownyConquest() { return townyConquest != null && townyConquest.isEnabled(); }
    public boolean hasEssentials() { return essentials != null && essentials.isEnabled(); }
    public boolean hasDynmap() { return dynmap != null && dynmap.isEnabled(); }
    public boolean hasProtocolLib() { return protocolLib != null && protocolLib.isEnabled(); }
}