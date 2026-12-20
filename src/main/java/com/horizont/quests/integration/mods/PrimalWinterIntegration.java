package com.horizont.quests.integration.mods;

import com.horizont.quests.HorizontQuests;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.util.logging.Logger;

public class PrimalWinterIntegration extends ModIntegration {
    private static final Logger log = Logger.getLogger("HorizontQuests.PrimalWinterIntegration");

    public PrimalWinterIntegration(HorizontQuests plugin) {
        super(plugin);
    }

    @Override
    public String getModId() {
        return "PrimalWinter";
    }

    @Override
    public String getModName() {
        return "Primal Winter";
    }

    @Override
    public void init() {
        if (!checkModLoaded()) {
            log.info("§cPrimal Winter не загружен, интеграция отключена");
            return;
        }
        available = true;
        log.info("§aPrimal Winter интеграция инициализирована");
    }

    public boolean isPrimalWinterBiome(Location location) {
        String biomeKey = location.getBlock().getBiome().getKey().toString();
        return biomeKey.startsWith("primalwinter:");
    }

    public boolean isFrozenWasteland(Location location) {
        String biomeKey = location.getBlock().getBiome().getKey().toString();
        return biomeKey.equals("primalwinter:frozen_wasteland");
    }

    public boolean isFrozenEntity(Entity entity) {
        // Check if entity is from Primal Winter
        String entityKey = entity.getType().getKey().toString();
        return entityKey.startsWith("primalwinter:");
    }

    public boolean hasFrozenHeart(Player player) {
        // Check if player has Frozen Heart item
        return player.getInventory().contains(org.bukkit.Material.matchMaterial("primalwinter:frozen_heart"));
    }

    public void onStructureFound(Location location, String structureId) {
        // Event: Primal Winter structure found
    }
}