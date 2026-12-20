package com.horizont.quests.integration.mods;

import com.horizont.quests.HorizontQuests;
import org.bukkit.plugin.Plugin;

public abstract class ModIntegration {
    protected final HorizontQuests plugin;
    protected boolean available = false;

    public ModIntegration(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    public abstract String getModId();
    public abstract String getModName();

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public void init() {
        // Override in subclasses
    }

    protected Plugin getModPlugin() {
        return plugin.getServer().getPluginManager().getPlugin(getModId());
    }

    protected boolean checkModLoaded() {
        Plugin modPlugin = getModPlugin();
        return modPlugin != null && modPlugin.isEnabled();
    }
}