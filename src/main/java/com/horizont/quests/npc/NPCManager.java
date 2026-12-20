package com.horizont.quests.npc;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Quest;
import com.horizont.quests.core.PlayerQuestManager;
import com.horizont.quests.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class NPCManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.NPCManager");
    private final Map<Integer, NPCData> npcDataMap = new ConcurrentHashMap<>();
    private final File npcFile;
    private Object citizensAPI;
    private Object npcRegistry;

    public NPCManager(HorizontQuests plugin) {
        this.plugin = plugin;
        this.npcFile = new File(plugin.getDataFolder(), "npcs.yml");
        initCitizens();
        loadNPCs();
    }

    private void initCitizens() {
        try {
            citizensAPI = Class.forName("net.citizensnpcs.api.CitizensAPI").getMethod("getNPCRegistry").invoke(null);
            npcRegistry = citizensAPI;
            log.info("§aCitizens API подключён через reflection");
        } catch (Exception e) {
            log.warning("Citizens не найден, NPC будут недоступны: " + e.getMessage());
        }
    }

    public void loadNPCs() {
        if (!npcFile.exists()) {
            createDefaultNPCs();
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(npcFile);
        for (String key : config.getKeys(false)) {
            try {
                NPCData data = parseNPCData(key, config.getConfigurationSection(key));
                if (data != null) {
                    spawnNPC(data);
                    npcDataMap.put(data.id(), data);
                }
            } catch (Exception e) {
                log.warning("Ошибка загрузки NPC " + key + ": " + e.getMessage());
            }
        }
        log.info("§aЗагружено NPC: " + npcDataMap.size());
    }

    private NPCData parseNPCData(String key, org.bukkit.configuration.ConfigurationSection section) {
        if (section == null) return null;

        String name = section.getString("name", key);
        String locationStr = section.getString("location");
        String skin = section.getString("skin", "Steve");
        List<String> traits = section.getStringList("traits");
        List<String> questIds = section.getStringList("quests");

        if (locationStr == null) return null;

        String[] locParts = locationStr.split(",");
        if (locParts.length < 4) return null;

        World world = Bukkit.getWorld(locParts[0].trim());
        if (world == null) return null;

        Location location = new Location(world,
                Double.parseDouble(locParts[1].trim()),
                Double.parseDouble(locParts[2].trim()),
                Double.parseDouble(locParts[3].trim()));
        if (locParts.length >= 6) {
            location.setYaw(Float.parseFloat(locParts[4].trim()));
            location.setPitch(Float.parseFloat(locParts[5].trim()));
        }

        return new NPCData(
                npcDataMap.size() + 1,
                name, location, skin, traits, questIds
        );
    }

    private void createDefaultNPCs() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("frost_guardian.name", "§b§lЛедяной Страж");
        config.set("frost_guardian.location", "world, 100, 64, 100, 0, 0");
        config.set("frost_guardian.skin", "Steve");
        config.set("frost_guardian.traits", List.of("Sentinel", "LookClose"));
        config.set("frost_guardian.quests", List.of("quest_ice_age"));
        
        try {
            config.save(npcFile);
        } catch (IOException e) {
            log.severe("Ошибка создания npcs.yml: " + e.getMessage());
        }
    }

    public void spawnNPC(NPCData data) {
        if (npcRegistry == null) {
            log.warning("Citizens не доступен, не могу заспавнить NPC: " + data.name());
            return;
        }

        try {
            // Create NPC via reflection
            Method createNPC = npcRegistry.getClass().getMethod("createNPC", EntityType.class, String.class);
            Object npc = createNPC.invoke(npcRegistry, EntityType.PLAYER, data.name());
            
            // Set persistent
            Method dataMethod = npc.getClass().getMethod("data");
            Object npcData = dataMethod.invoke(npc);
            Method setPersistent = npcData.getClass().getMethod("setPersistent", boolean.class);
            setPersistent.invoke(npcData, data.traits().contains("Persistent"));
            
            // Add traits
            if (data.traits().contains("Sentinel")) {
                addTrait(npc, "net.citizensnpcs.trait.SentinelTrait");
            }
            if (data.traits().contains("LookClose")) {
                addTrait(npc, "net.citizensnpcs.trait.LookClose");
            }

            // Spawn
            Method spawn = npc.getClass().getMethod("spawn", Location.class);
            spawn.invoke(npc, data.location());

            // Get NPC ID
            Method getId = npc.getClass().getMethod("getId");
            int npcId = (int) getId.invoke(npc);

            npcDataMap.put(npcId, new NPCData(
                    npcId, data.name(), data.location(), data.skin(), data.traits(), data.questIds()
            ));

            log.info("§aNPC заспавнен: " + data.name() + " (ID: " + npcId + ")");
        } catch (Exception e) {
            log.severe("Ошибка спавна NPC " + data.name() + ": " + e.getMessage());
        }
    }

    private void addTrait(Object npc, String traitClassName) {
        try {
            Class<?> traitClass = Class.forName(traitClassName);
            Method addTrait = npc.getClass().getMethod("addTrait", Class.class);
            addTrait.invoke(npc, traitClass);
        } catch (Exception e) {
            log.warning("Не удалось добавить трейт " + traitClassName + ": " + e.getMessage());
        }
    }

    public void showQuestDialogue(Player player, NPCData npcData) {
        List<String> availableQuests = new ArrayList<>();
        for (String questId : npcData.questIds()) {
            Quest quest = plugin.getQuestManager().getQuest(questId);
            if (quest != null && quest.canStart(player) && 
                    !plugin.getPlayerQuestManager().hasActiveQuest(player.getUniqueId(), questId) &&
                    !plugin.getPlayerQuestManager().hasCompletedQuest(player.getUniqueId(), questId)) {
                availableQuests.add(questId);
            }
        }

        if (availableQuests.isEmpty()) {
            MessageUtil.send(player, "npc_no_quests");
            return;
        }

        StringBuilder msg = new StringBuilder();
        msg.append(MessageUtil.format("npc_dialogue_start", npcData.name(), "§7Добро пожаловать! У меня есть задания для тебя."));
        msg.append("\n");

        for (int i = 0; i < availableQuests.size(); i++) {
            Quest quest = plugin.getQuestManager().getQuest(availableQuests.get(i));
            if (quest != null) {
                msg.append(MessageUtil.format("npc_dialogue_option", i + 1, quest.getDisplayName()));
                msg.append("\n");
            }
        }

        player.sendMessage(msg.toString());
    }

    public NPCData getNPCData(int npcId) {
        return npcDataMap.get(npcId);
    }

    public Collection<NPCData> getAllNPCs() {
        return Collections.unmodifiableCollection(npcDataMap.values());
    }

    public void saveNPCs() {
        YamlConfiguration config = new YamlConfiguration();
        for (NPCData data : npcDataMap.values()) {
            String key = "npc_" + data.id();
            config.set(key + ".name", data.name());
            config.set(key + ".location", data.location().getWorld().getName() + ", " + 
                    data.location().getX() + ", " + data.location().getY() + ", " + 
                    data.location().getZ() + ", " + data.location().getYaw() + ", " + data.location().getPitch());
            config.set(key + ".skin", data.skin());
            config.set(key + ".traits", data.traits());
            config.set(key + ".quests", data.questIds());
        }
        try {
            config.save(npcFile);
        } catch (IOException e) {
            log.severe("Ошибка сохранения NPC: " + e.getMessage());
        }
    }

    public void createNPC(Player player, String name, List<String> traits, List<String> questIds) {
        if (npcRegistry == null) {
            MessageUtil.send(player, "§cCitizens не установлен!");
            return;
        }

        Location loc = player.getLocation();
        NPCData data = new NPCData(-1, name, loc, "Steve", traits, questIds);
        spawnNPC(data);
        MessageUtil.send(player, "§aNPC создан: " + name);
    }

    public record NPCData(
            int id,
            String name,
            Location location,
            String skin,
            List<String> traits,
            List<String> questIds
    ) {}
}