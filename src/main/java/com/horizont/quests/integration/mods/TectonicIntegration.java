package com.horizont.quests.integration.mods;

import com.horizont.quests.HorizontQuests;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.logging.Logger;

public class TectonicIntegration extends ModIntegration {
    private static final Logger log = Logger.getLogger("HorizontQuests.TectonicIntegration");

    public TectonicIntegration(HorizontQuests plugin) {
        super(plugin);
    }

    @Override
    public String getModId() {
        return "Tectonic";
    }

    @Override
    public String getModName() {
        return "Tectonic";
    }

    @Override
    public void init() {
        if (!checkModLoaded()) {
            log.info("§cTectonic не загружен, интеграция отключена");
            return;
        }
        available = true;
        log.info("§aTectonic интеграция инициализирована");
    }

    public boolean isTectonicBiome(Location location) {
        // Check if location is in a Tectonic biome
        String biomeKey = location.getBlock().getBiome().getKey().toString();
        return biomeKey.startsWith("tectonic:");
    }

    public boolean isHighAltitude(Location location) {
        // Tectonic adds high mountains
        return location.getY() > 256;
    }

    public String getTectonicBiome(Location location) {
        return location.getBlock().getBiome().getKey().toString();
    }
}