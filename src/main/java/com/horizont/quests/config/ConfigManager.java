package com.horizont.quests.config;

import com.horizont.quests.HorizontQuests;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.logging.Logger;

public class ConfigManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.ConfigManager");
    
    private FileConfiguration config;
    private FileConfiguration messages;
    private File configFile;
    private File messagesFile;

    public ConfigManager(HorizontQuests plugin) {
        this.plugin = plugin;
        loadConfigs();
    }

    private void loadConfigs() {
        configFile = new File(plugin.getDataFolder(), "config.yml");
        messagesFile = new File(plugin.getDataFolder(), "messages.yml");

        if (!configFile.exists()) {
            plugin.saveResource("config.yml", false);
        }
        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }

        config = YamlConfiguration.loadConfiguration(configFile);
        messages = YamlConfiguration.loadConfiguration(messagesFile);
    }

    public void reload() {
        config = YamlConfiguration.loadConfiguration(configFile);
        messages = YamlConfiguration.loadConfiguration(messagesFile);
        log.info("Конфиги перезагружены");
    }

    public void saveConfig() {
        try {
            config.save(configFile);
        } catch (IOException e) {
            log.severe("Ошибка сохранения config.yml: " + e.getMessage());
        }
    }

    public void saveMessages() {
        try {
            messages.save(messagesFile);
        } catch (IOException e) {
            log.severe("Ошибка сохранения messages.yml: " + e.getMessage());
        }
    }

    public FileConfiguration getConfig() { return config; }
    public FileConfiguration getMessages() { return messages; }

    // Helper methods
    public String getString(String path) { return config.getString(path); }
    public String getString(String path, String def) { return config.getString(path, def); }
    public int getInt(String path) { return config.getInt(path); }
    public int getInt(String path, int def) { return config.getInt(path, def); }
    public long getLong(String path) { return config.getLong(path); }
    public long getLong(String path, long def) { return config.getLong(path, def); }
    public double getDouble(String path) { return config.getDouble(path); }
    public double getDouble(String path, double def) { return config.getDouble(path, def); }
    public boolean getBoolean(String path) { return config.getBoolean(path); }
    public boolean getBoolean(String path, boolean def) { return config.getBoolean(path, def); }
    public List<String> getStringList(String path) { return config.getStringList(path); }
    public List<?> getList(String path) { return config.getList(path); }
    public boolean contains(String path) { return config.contains(path); }
    public ConfigurationSection getSection(String path) { return config.getConfigurationSection(path); }

    public String getMessage(String path) { return messages.getString(path, "§cMissing message: " + path); }
    public String getMessage(String path, String def) { return messages.getString(path, def); }
    public List<String> getMessageList(String path) { return messages.getStringList(path); }

    public void set(String path, Object value) { config.set(path, value); }
    public void setMessage(String path, Object value) { messages.set(path, value); }
}