package com.horizont.quests.config;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.core.QuestManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Stream;

public class QuestLoader {
    private final HorizontQuests plugin;
    private final QuestManager questManager;
    private final Logger log = Logger.getLogger("HorizontQuests.QuestLoader");

    public QuestLoader(HorizontQuests plugin) {
        this.plugin = plugin;
        this.questManager = plugin.getQuestManager();
    }

    public void loadAllPackages() {
        File packagesDir = new File(plugin.getDataFolder(), "packages");
        if (!packagesDir.exists()) {
            packagesDir.mkdirs();
            createDefaultPackages(packagesDir);
        }

        loadPackagesRecursive(packagesDir.toPath(), "");
        log.info("§aВсего загружено квестов: " + questManager.getAllQuests().size());
    }

    private void loadPackagesRecursive(Path dir, String prefix) {
        try (Stream<Path> stream = Files.list(dir)) {
            stream.forEach(path -> {
                if (Files.isDirectory(path)) {
                    loadPackagesRecursive(path, prefix + path.getFileName() + ".");
                } else if (path.toString().endsWith(".yml") || path.toString().endsWith(".yaml")) {
                    loadPackageFile(path, prefix);
                }
            });
        } catch (IOException e) {
            log.severe("Ошибка сканирования папки пакетов: " + e.getMessage());
        }
    }

    private void loadPackageFile(Path file, String prefix) {
        try {
            YamlConfiguration config = YamlConfiguration.loadConfiguration(file.toFile());
            
            for (String questKey : config.getKeys(false)) {
                @SuppressWarnings("unchecked")
                Map<String, Object> questConfig = (Map<String, Object>) config.get(questKey);
                if (questConfig == null) continue;

                String questId = (String) questConfig.getOrDefault("id", prefix + questKey);
                questConfig.put("id", questId);

                var quest = questManager.buildQuestFromConfig(questId, questConfig);
                if (quest != null) {
                    questManager.registerQuest(quest);
                    if (plugin.getConfigManager().getBoolean("debug", false)) {
                        log.info("§7[DEBUG] Загружен квест: " + questId + " из " + file.getFileName());
                    }
                }
            }
        } catch (Exception e) {
            log.severe("Ошибка загрузки пакета " + file + ": " + e.getMessage());
        }
    }

    private void createDefaultPackages(File packagesDir) {
        // Main quests
        File mainDir = new File(packagesDir, "main");
        mainDir.mkdirs();
        createDefaultMainQuests(mainDir);

        // Daily quests
        File dailyDir = new File(packagesDir, "daily");
        dailyDir.mkdirs();
        createDefaultDailyQuests(dailyDir);

        // Weekly quests
        File weeklyDir = new File(packagesDir, "weekly");
        weeklyDir.mkdirs();
        createDefaultWeeklyQuests(weeklyDir);

        // Event quests
        File eventDir = new File(packagesDir, "event");
        eventDir.mkdirs();
        createDefaultEventQuests(eventDir);

        // Combat quests
        File combatDir = new File(packagesDir, "combat");
        combatDir.mkdirs();
        createDefaultCombatQuests(combatDir);

        // Economy quests
        File economyDir = new File(packagesDir, "economy");
        economyDir.mkdirs();
        createDefaultEconomyQuests(economyDir);

        // Nation quests
        File nationDir = new File(packagesDir, "nation");
        nationDir.mkdirs();
        createDefaultNationQuests(nationDir);
    }

    private void createDefaultMainQuests(File dir) {
        String yaml = """
            quest_ice_age:
              id: "quest_ice_age"
              name: "§b§l❄ Вечная Зима: Начало"
              display_name: "§b§l❄ Вечная Зима: Начало"
              description: |
                §7Мир поглотила вечная зима. Найди источник холода.
                §7Награда: §6§l1000$ §r§7и §b§lЗамороженный ключ
              category: "main"
              difficulty: "HARD"
              difficulty_level: 3
              cooldown: 86400
              max_completions: 1
              party_allowed: false
              min_players: 1
              max_players: 1
              objectives:
                find_frozen_heart:
                  type: "DISCOVER"
                  id: "find_frozen_heart"
                  name: "§bНайди §b§lСердце Зимы"
                  target: "primalwinter:frozen_heart"
                  amount: 1
                  notify_progress: true
                  notify_complete: "§a§l[Прогресс] §r§7Ты нашел §b§lСердце Зимы§r§7!"
                  display:
                    icon: "PRISMARINE_CRYSTAL"
                    name: "§bНайди §b§lСердце Зимы"
                    description: "Найди замерзшее сердце в ледяных пещерах Primal Winter."
                survive_cold:
                  type: "SURVIVE"
                  id: "survive_cold"
                  name: "§cВыживи в экстремальном холоде"
                  time: 1200
                  biome: "primalwinter:frozen_wasteland"
                  notify_start: "§c§l[Вызов] §r§7Выживи в экстремальном холоде 10 минут!"
                  notify_progress: true
                  notify_complete: "§a§l[Выжил] §r§7Ты выжил в ледяном аду!"
                  display:
                    icon: "SNOWBALL"
                    name: "§cВыживи в холоде"
                    description: "Пробыв 10 минут в биоме Frozen Wasteland при температуре ниже -10°C."
              rewards:
                money: 1000
                experience: 500
                items:
                  - "minecraft:diamond 10"
                  - "primalwinter:frozen_key 1"
                  - "create:frost_gear 1"
                commands:
                  - "lp user %player% permission set horizontquests.winter.completed true"
                  - "broadcast §6%player% §r§lзавершил квест §b§lВечная Зима: Начало§r!"
                permissions:
                  - "horizontquests.winter.completed"
                reputation:
                  faction: "horizont_winter"
                  amount: 100
                towny:
                  claim_blocks: 10
                  nation_reputation:
                    nation: "winter_empire"
                    amount: 50
              conditions:
                - type: "LEVEL_MIN"
                  level: 10
                - type: "PERMISSION"
                  permission: "horizontquests.winter"
                - type: "QUEST_NOT_ACTIVE"
                  quest: "quest_ice_age"
                - type: "WORLD"
                  worlds: ["world"]
                - type: "BIOME"
                  biomes: ["minecraft:snowy_plains", "primalwinter:frozen_wasteland"]
                - type: "TEMPERATURE"
                  max: -5
              settings:
                auto_accept: false
                share_progress: false
                abandon_on_death: false
                abandon_on_quit: true
                show_in_compass: true
                show_particles: true
                show_on_map: true
                announce_start: true
                announce_complete: true
                show_in_quest_book: true
              display:
                icon: "PRISMARINE_CRYSTAL"
                name: "§b§l❄ Вечная Зима: Начало"
            """;
        saveYaml(new File(dir, "main.yml"), yaml);
    }

    private void createDefaultDailyQuests(File dir) {
        String yaml = """
            daily_kill_strays:
              id: "daily_kill_strays"
              name: "§e§lЕжедневная охота: Стрелы"
              display_name: "§e§lЕжедневная охота: Стрелы"
              description: "§7Убейте 20 снов (Stray) в снежных биомах."
              category: "daily"
              difficulty: "EASY"
              difficulty_level: 1
              cooldown: 86400
              max_completions: 1
              objectives:
                kill_strays:
                  type: "KILL"
                  id: "kill_strays"
                  name: "§cУбить 20 Стрелов"
                  target: "minecraft:stray"
                  amount: 20
                  notify_progress: true
                  notify_complete: "§a§l[Охота завершена] §r§7Все стрелы уничтожены!"
                  display:
                    icon: "DIAMOND_SWORD"
                    name: "§cУбить Стрелов"
                    description: "Убить 20 снов в снежных биомах"
              rewards:
                money: 200
                experience: 100
                items:
                  - "minecraft:arrow 64"
              conditions:
                - type: "BIOME"
                  biomes: ["minecraft:snowy_plains", "minecraft:frozen_peaks", "primalwinter:frozen_wasteland"]
              display:
                icon: "BOW"
                name: "§e§lОхота на Стрелов"
            """;
        saveYaml(new File(dir, "daily.yml"), yaml);
    }

    private void createDefaultWeeklyQuests(File dir) {
        String yaml = """
            weekly_build_ice_palace:
              id: "weekly_build_ice_palace"
              name: "§d§lЕженедельное строительство: Ледяной дворец"
              display_name: "§d§lЕженедельное строительство: Ледяной дворец"
              description: "§7Постройте 500 снежных блоков за неделю."
              category: "weekly"
              difficulty: "NORMAL"
              difficulty_level: 2
              cooldown: 604800
              max_completions: 1
              objectives:
                place_snow_blocks:
                  type: "PLACE"
                  id: "place_snow_blocks"
                  name: "§eПоставить 500 снежных блоков"
                  target: "minecraft:snow_block"
                  amount: 500
                  notify_progress: true
                  notify_complete: "§a§l[Строительство завершено] §r§7Ледяной дворец построен!"
                  display:
                    icon: "SNOW_BLOCK"
                    name: "§eПостроить дворец"
                    description: "Поставить 500 снежных блоков"
              rewards:
                money: 1000
                experience: 500
                items:
                  - "minecraft:packed_ice 64"
                  - "minecraft:blue_ice 32"
              display:
                icon: "SNOW_BLOCK"
                name: "§d§lЛедяной дворец"
            """;
        saveYaml(new File(dir, "weekly.yml"), yaml);
    }

    private void createDefaultEventQuests(File dir) {
        File primalWinterDir = new File(dir, "primal_winter");
        primalWinterDir.mkdirs();
        String yaml = """
            event_primal_winter_survival:
              id: "event_primal_winter_survival"
              name: "§b§lСобытие: Выживание в Primal Winter"
              display_name: "§b§lСобытие: Выживание в Primal Winter"
              description: "§7Выживи 15 минут в биоме Frozen Wasteland во время бураны."
              category: "event"
              difficulty: "HARD"
              difficulty_level: 3
              cooldown: 0
              max_completions: 1
              objectives:
                survive_blizzard:
                  type: "SURVIVE"
                  id: "survive_blizzard"
                  name: "§cВыжить в буране 15 минут"
                  time: 900
                  biome: "primalwinter:frozen_wasteland"
                  notify_start: "§c§l[Буран] §r§7Выживи 15 минут в ледяном аду!"
                  notify_progress: true
                  notify_complete: "§a§l[Выжил] §r§7Ты пережил бурану!"
                  display:
                    icon: "SNOWBALL"
                    name: "§cВыжить в буране"
                    description: "Выжить 15 минут в Frozen Wasteland"
              rewards:
                money: 2000
                experience: 1000
                items_custom:
                  - item: "primalwinter:frozen_heart"
                    amount: 1
                    nbt: '{display:{Name:"{\\"text\\":\\"§b§lЛедяное Сердце\\",\\"color\\":\\"aqua\\",\\"bold\\":true}",Lore:["{\\"text\\":\\"§7Сердце вечной зимы\\",\\"color\\":\\"gray\\"}"]}}'
              conditions:
                - type: "TEMPERATURE"
                  max: -15
                - type: "BIOME"
                  biomes: ["primalwinter:frozen_wasteland"]
              display:
                icon: "PRISMARINE_CRYSTAL"
                name: "§b§lВыживание в буране"
            """;
        saveYaml(new File(primalWinterDir, "survival.yml"), yaml);
    }

    private void createDefaultCombatQuests(File dir) {
        String yaml = """
            combat_kill_frozen_wanderers:
              id: "combat_kill_frozen_wanderers"
              name: "§c§lБойцовский вызов: Замерзшие странники"
              display_name: "§c§lБойцовский вызов: Замерзшие странники"
              description: "§7Убейте 30 замерзших странников (Primal Winter)."
              category: "combat"
              difficulty: "HARD"
              difficulty_level: 3
              cooldown: 3600
              max_completions: 0
              objectives:
                kill_wanderers:
                  type: "KILL"
                  id: "kill_wanderers"
                  name: "§cУбить 30 Замерзших странников"
                  target: "primalwinter:frozen_wanderer"
                  amount: 30
                  notify_progress: true
                  notify_complete: "§a§l[Охота завершена] §r§7Все странники повержены!"
                  display:
                    icon: "DIAMOND_SWORD"
                    name: "§cУбить Замерзших странников"
                    description: "Убить 30 замерзших странников"
              rewards:
                money: 500
                experience: 300
                items:
                  - "minecraft:iron_sword 1"
              display:
                icon: "DIAMOND_SWORD"
                name: "§c§lЗамерзшие странники"
            """;
        saveYaml(new File(dir, "combat.yml"), yaml);
    }

    private void createDefaultEconomyQuests(File dir) {
        String yaml = """
            economy_deliver_ice:
              id: "economy_deliver_ice"
              name: "§e§lЭкономическая миссия: Доставка льда"
              display_name: "§e§lЭкономическая миссия: Доставка льда"
              description: "§7Доставить 64 упакованного льда к NPC Торговец Ледом."
              category: "economy"
              difficulty: "NORMAL"
              difficulty_level: 2
              cooldown: 1800
              max_completions: 0
              objectives:
                deliver_ice:
                  type: "DELIVER"
                  id: "deliver_ice"
                  name: "§eДоставить 64 упакованных льда"
                  target: "minecraft:packed_ice"
                  amount: 64
                  npc: "ice_merchant"
                  notify_progress: true
                  notify_complete: "§a§l[Доставка завершена] §r§7Лед доставлен!"
                  display:
                    icon: "PACKED_ICE"
                    name: "§eДоставка льда"
                    description: "Доставить 64 упакованных льда к Торговцу Ледом"
              rewards:
                money: 800
                experience: 200
                items:
                  - "minecraft:blue_ice 16"
              display:
                icon: "PACKED_ICE"
                name: "§e§lДоставка льда"
            """;
        saveYaml(new File(dir, "economy.yml"), yaml);
    }

    private void createDefaultNationQuests(File dir) {
        String yaml = """
            nation_defend_town:
              id: "nation_defend_town"
              name: "§d§lНациональная миссия: Защита города"
              display_name: "§d§lНациональная миссия: Защита города"
              description: "§7Защитите город от рейда. Убейте 50 врагов в чанках города."
              category: "nation"
              difficulty: "EXTREME"
              difficulty_level: 4
              cooldown: 86400
              max_completions: 1
              party_allowed: true
              min_players: 3
              max_players: 10
              objectives:
                kill_enemies_in_town:
                  type: "KILL"
                  id: "kill_enemies_in_town"
                  name: "§cУбить 50 врагов в городе"
                  target: "minecraft:zombie"
                  amount: 50
                  notify_progress: true
                  notify_complete: "§a§l[Город защищен] §r§7Враги отброшены!"
                  display:
                    icon: "DIAMOND_SWORD"
                    name: "§cЗащита города"
                    description: "Убить 50 врагов в чанках города"
              rewards:
                money: 5000
                experience: 2000
                towny:
                  claim_blocks: 50
                  nation_reputation:
                    nation: "winter_empire"
                    amount: 200
                  town_bank: 10000
              conditions:
                - type: "TOWNY_TOWN"
                  towns: ["winterhold", "frosthold"]
              display:
                icon: "BANNER"
                name: "§d§lЗащита города"
            """;
        saveYaml(new File(dir, "town_quests.yml"), yaml);
    }

    private void saveYaml(File file, String content) {
        try {
            Files.writeString(file.toPath(), content);
        } catch (IOException e) {
            log.severe("Ошибка создания файла " + file + ": " + e.getMessage());
        }
    }

    public void reloadPackages() {
        questManager.getAllQuests().forEach(q -> questManager.unregisterQuest(q.getId()));
        loadAllPackages();
    }
}