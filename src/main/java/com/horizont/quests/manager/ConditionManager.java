package com.horizont.quests.manager;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Condition;
import com.horizont.quests.api.Condition.ConditionType;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.World;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class ConditionManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.ConditionManager");
    private final Map<ConditionType, ConditionFactory<?>> factories = new ConcurrentHashMap<>();

    public ConditionManager(HorizontQuests plugin) {
        this.plugin = plugin;
        registerDefaultFactories();
    }

    private void registerDefaultFactories() {
        factories.put(ConditionType.PERMISSION, config -> new PermissionCondition((String) config.get("permission")));
        factories.put(ConditionType.LEVEL_MIN, config -> new LevelMinCondition(((Number) config.get("level")).intValue()));
        factories.put(ConditionType.LEVEL_MAX, config -> new LevelMaxCondition(((Number) config.get("level")).intValue()));
        factories.put(ConditionType.PERMISSION_GROUP, config -> new PermissionGroupCondition(plugin, config));
        factories.put(ConditionType.TOWNY_TOWN, config -> new TownyTownCondition(plugin, config));
        factories.put(ConditionType.TOWNY_NATION, config -> new TownyNationCondition(plugin, config));
        factories.put(ConditionType.QUEST_COMPLETED, config -> new QuestCompletedCondition(plugin, (String) config.get("quest")));
        factories.put(ConditionType.QUEST_NOT_ACTIVE, config -> new QuestNotActiveCondition(plugin, (String) config.get("quest")));
        factories.put(ConditionType.TIME_PLAYED_MIN, config -> new TimePlayedMinCondition(((Number) config.get("level")).longValue()));
        factories.put(ConditionType.WORLD, config -> new WorldCondition(config));
        factories.put(ConditionType.BIOME, config -> new BiomeCondition(config));
        factories.put(ConditionType.DIMENSION, config -> new DimensionCondition(config));
        factories.put(ConditionType.TIME_OF_DAY, config -> new TimeOfDayCondition(config));
        factories.put(ConditionType.TIME_OF_DAY_RANGE, config -> new TimeOfDayRangeCondition(config));
        factories.put(ConditionType.WEATHER, config -> new WeatherCondition(config));
        factories.put(ConditionType.TEMPERATURE, config -> new TemperatureCondition(config));
        factories.put(ConditionType.BLOCK, config -> new BlockCondition(config));
        factories.put(ConditionType.ENTITY, config -> new EntityCondition(config));
        factories.put(ConditionType.SEASON, config -> new SeasonCondition(config));
    }

    public Condition buildCondition(Map<String, Object> config) {
        String typeStr = (String) config.getOrDefault("type", "CUSTOM");
        ConditionType type = ConditionType.fromString(typeStr);
        
        @SuppressWarnings("unchecked")
        ConditionFactory<Condition> factory = (ConditionFactory<Condition>) factories.get(type);
        if (factory == null) {
            log.warning("Неизвестный тип условия: " + typeStr);
            return null;
        }

        try {
            return factory.create(config);
        } catch (Exception e) {
            log.severe("Ошибка создания условия " + typeStr + ": " + e.getMessage());
            return null;
        }
    }

    public boolean checkAll(Player player, List<Condition> conditions) {
        for (Condition condition : conditions) {
            if (!condition.check(player)) {
                return false;
            }
        }
        return true;
    }

    public void registerFactory(ConditionType type, ConditionFactory<?> factory) {
        factories.put(type, factory);
    }

    public interface ConditionFactory<T extends Condition> {
        T create(Map<String, Object> config);
    }

    // ==================== CONDITION IMPLEMENTATIONS ====================
    public static class PermissionCondition implements Condition {
        private final String permission;
        public PermissionCondition(String permission) { this.permission = permission; }
        @Override public boolean check(Player player) { return player.hasPermission(permission); }
        @Override public String getDescription() { return "Пермишен: " + permission; }
        @Override public ConditionType getType() { return ConditionType.PERMISSION; }
    }

    public static class LevelMinCondition implements Condition {
        private final int level;
        public LevelMinCondition(int level) { this.level = level; }
        @Override public boolean check(Player player) { return player.getLevel() >= level; }
        @Override public String getDescription() { return "Мин. уровень: " + level; }
        @Override public ConditionType getType() { return ConditionType.LEVEL_MIN; }
    }

    public static class LevelMaxCondition implements Condition {
        private final int level;
        public LevelMaxCondition(int level) { this.level = level; }
        @Override public boolean check(Player player) { return player.getLevel() <= level; }
        @Override public String getDescription() { return "Макс. уровень: " + level; }
        @Override public ConditionType getType() { return ConditionType.LEVEL_MAX; }
    }

    public static class PermissionGroupCondition implements Condition {
        private final HorizontQuests plugin;
        private final Set<String> groups;
        public PermissionGroupCondition(HorizontQuests plugin, Map<String, Object> config) { 
            this.plugin = plugin; 
            List<?> groups = (List<?>) config.get("groups");
            this.groups = new HashSet<>(groups.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) {
            try {
                Class<?> luckPermsClass = Class.forName("me.lucko.luckperms.LuckPermsProvider");
                Object luckPerms = luckPermsClass.getMethod("get").invoke(null);
                Object userManager = luckPerms.getClass().getMethod("getUserManager").invoke(luckPerms);
                Object user = userManager.getClass().getMethod("getUser", UUID.class).invoke(userManager, player.getUniqueId());
                if (user == null) return false;
                Object queryOptions = user.getClass().getMethod("getQueryOptions").invoke(user);
                Object inheritedGroups = user.getClass().getMethod("getInheritedGroups", queryOptions.getClass()).invoke(user, queryOptions);
                return ((Collection<?>) inheritedGroups).stream().anyMatch(g -> groups.contains(g.toString()));
            } catch (Exception e) {
                return false;
            }
        }
        @Override public String getDescription() { return "Группа: " + String.join(", ", groups); }
        @Override public ConditionType getType() { return ConditionType.PERMISSION_GROUP; }
    }

    public static class TownyTownCondition implements Condition {
        private final HorizontQuests plugin;
        private final Set<String> towns;
        public TownyTownCondition(HorizontQuests plugin, Map<String, Object> config) { 
            this.plugin = plugin; 
            List<?> towns = (List<?>) config.get("towns");
            this.towns = new HashSet<>(towns.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) {
            try {
                Class<?> townyAPIClass = Class.forName("com.palmergames.bukkit.towny.TownyAPI");
                Object instance = townyAPIClass.getMethod("getInstance").invoke(null);
                Object universe = instance.getClass().getMethod("getTownyUniverse").invoke(instance);
                Object resident = universe.getClass().getMethod("getResident", UUID.class).invoke(universe, player.getUniqueId());
                if (resident == null) return false;
                Object town = resident.getClass().getMethod("getTown").invoke(resident);
                if (town == null) return false;
                String townName = (String) town.getClass().getMethod("getName").invoke(town);
                return towns.contains(townName);
            } catch (Exception e) {
                return false;
            }
        }
        @Override public String getDescription() { return "Город: " + String.join(", ", towns); }
        @Override public ConditionType getType() { return ConditionType.TOWNY_TOWN; }
    }

    public static class TownyNationCondition implements Condition {
        private final HorizontQuests plugin;
        private final Set<String> nations;
        public TownyNationCondition(HorizontQuests plugin, Map<String, Object> config) { 
            this.plugin = plugin; 
            List<?> nations = (List<?>) config.get("nations");
            this.nations = new HashSet<>(nations.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) {
            try {
                Class<?> townyAPIClass = Class.forName("com.palmergames.bukkit.towny.TownyAPI");
                Object instance = townyAPIClass.getMethod("getInstance").invoke(null);
                Object universe = instance.getClass().getMethod("getTownyUniverse").invoke(instance);
                Object resident = universe.getClass().getMethod("getResident", UUID.class).invoke(universe, player.getUniqueId());
                if (resident == null) return false;
                Object town = resident.getClass().getMethod("getTown").invoke(resident);
                if (town == null) return false;
                Object nation = town.getClass().getMethod("getNation").invoke(town);
                if (nation == null) return false;
                String nationName = (String) nation.getClass().getMethod("getName").invoke(nation);
                return nations.contains(nationName);
            } catch (Exception e) {
                return false;
            }
        }
        @Override public String getDescription() { return "Нация: " + String.join(", ", nations); }
        @Override public ConditionType getType() { return ConditionType.TOWNY_NATION; }
    }

    public static class QuestCompletedCondition implements Condition {
        private final HorizontQuests plugin;
        private final String questId;
        public QuestCompletedCondition(HorizontQuests plugin, String questId) { this.plugin = plugin; this.questId = questId; }
        @Override public boolean check(Player player) {
            return plugin.getPlayerQuestManager().hasCompletedQuest(player.getUniqueId(), questId);
        }
        @Override public String getDescription() { return "Завершён квест: " + questId; }
        @Override public ConditionType getType() { return ConditionType.QUEST_COMPLETED; }
    }

    public static class QuestNotActiveCondition implements Condition {
        private final HorizontQuests plugin;
        private final String questId;
        public QuestNotActiveCondition(HorizontQuests plugin, String questId) { this.plugin = plugin; this.questId = questId; }
        @Override public boolean check(Player player) {
            return !plugin.getPlayerQuestManager().hasActiveQuest(player.getUniqueId(), questId);
        }
        @Override public String getDescription() { return "Квест не активен: " + questId; }
        @Override public ConditionType getType() { return ConditionType.QUEST_NOT_ACTIVE; }
    }

    public static class TimePlayedMinCondition implements Condition {
        private final long minSeconds;
        public TimePlayedMinCondition(long minSeconds) { this.minSeconds = minSeconds; }
        @Override public boolean check(Player player) { 
            return player.getStatistic(org.bukkit.Statistic.PLAY_ONE_MINUTE) >= minSeconds; 
        }
        @Override public String getDescription() { return "Время игры: " + minSeconds + " сек"; }
        @Override public ConditionType getType() { return ConditionType.TIME_PLAYED_MIN; }
    }

    public static class WorldCondition implements Condition {
        private final Set<String> worlds;
        public WorldCondition(Map<String, Object> config) { 
            List<?> worlds = (List<?>) config.get("worlds");
            this.worlds = new HashSet<>(worlds.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) { return worlds.contains(player.getWorld().getName()); }
        @Override public String getDescription() { return "Мир: " + String.join(", ", worlds); }
        @Override public ConditionType getType() { return ConditionType.WORLD; }
    }

    public static class BiomeCondition implements Condition {
        private final Set<String> biomes;
        public BiomeCondition(Map<String, Object> config) { 
            List<?> biomes = (List<?>) config.get("biomes");
            this.biomes = new HashSet<>(biomes.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) { 
            String biomeKey = player.getLocation().getBlock().getBiome().getKey().toString();
            return biomes.contains(biomeKey) || biomes.contains(biomeKey.replace("minecraft:", ""));
        }
        @Override public String getDescription() { return "Биом: " + String.join(", ", biomes); }
        @Override public ConditionType getType() { return ConditionType.BIOME; }
    }

    public static class DimensionCondition implements Condition {
        private final Set<String> dimensions;
        public DimensionCondition(Map<String, Object> config) { 
            List<?> dims = (List<?>) config.get("dimensions");
            this.dimensions = new HashSet<>(dims.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) { 
            String dim = player.getWorld().getEnvironment().name().toLowerCase();
            return dimensions.contains(dim) || dimensions.contains("minecraft:" + dim);
        }
        @Override public String getDescription() { return "Измерение: " + String.join(", ", dimensions); }
        @Override public ConditionType getType() { return ConditionType.DIMENSION; }
    }

    public static class TimeOfDayCondition implements Condition {
        private final Set<String> times;
        public TimeOfDayCondition(Map<String, Object> config) { 
            List<?> times = (List<?>) config.get("times");
            this.times = new HashSet<>(times.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) {
            long time = player.getWorld().getTime() % 24000;
            String current = time < 12000 ? "day" : "night";
            return times.contains(current);
        }
        @Override public String getDescription() { return "Время: " + String.join(", ", times); }
        @Override public ConditionType getType() { return ConditionType.TIME_OF_DAY; }
    }

    public static class TimeOfDayRangeCondition implements Condition {
        private final long start;
        private final long end;
        public TimeOfDayRangeCondition(Map<String, Object> config) { 
            this.start = ((Number) config.get("start")).longValue();
            this.end = ((Number) config.get("end")).longValue();
        }
        @Override public boolean check(Player player) {
            long time = player.getWorld().getTime() % 24000;
            if (start <= end) return time >= start && time <= end;
            return time >= start || time <= end;
        }
        @Override public String getDescription() { return "Время: " + start + "-" + end + " ticks"; }
        @Override public ConditionType getType() { return ConditionType.TIME_OF_DAY_RANGE; }
    }

    public static class WeatherCondition implements Condition {
        private final Set<String> weatherTypes;
        public WeatherCondition(Map<String, Object> config) { 
            List<?> weather = (List<?>) config.get("weather");
            this.weatherTypes = new HashSet<>(weather.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) {
            World w = player.getWorld();
            if (w.hasStorm() && w.isThundering()) return weatherTypes.contains("thunder");
            if (w.hasStorm()) return weatherTypes.contains("rain") || weatherTypes.contains("snow");
            return weatherTypes.contains("clear");
        }
        @Override public String getDescription() { return "Погода: " + String.join(", ", weatherTypes); }
        @Override public ConditionType getType() { return ConditionType.WEATHER; }
    }

    public static class TemperatureCondition implements Condition {
        private final double min;
        private final double max;
        public TemperatureCondition(Map<String, Object> config) { 
            this.min = ((Number) config.getOrDefault("min", -50)).doubleValue();
            this.max = ((Number) config.getOrDefault("max", 50)).doubleValue();
        }
        @Override public boolean check(Player player) { return true; }
        @Override public String getDescription() { return "Температура: " + min + ".." + max + "°C"; }
        @Override public ConditionType getType() { return ConditionType.TEMPERATURE; }
    }

    public static class BlockCondition implements Condition {
        private final Set<String> blocks;
        public BlockCondition(Map<String, Object> config) { 
            List<?> blocks = (List<?>) config.get("blocks");
            this.blocks = new HashSet<>(blocks.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) {
            String block = player.getTargetBlockExact(5) != null 
                    ? player.getTargetBlockExact(5).getType().name().toLowerCase() 
                    : "";
            return blocks.contains(block) || blocks.contains("minecraft:" + block);
        }
        @Override public String getDescription() { return "Блок: " + String.join(", ", blocks); }
        @Override public ConditionType getType() { return ConditionType.BLOCK; }
    }

    public static class EntityCondition implements Condition {
        private final Set<String> entities;
        public EntityCondition(Map<String, Object> config) { 
            List<?> entities = (List<?>) config.get("entities");
            this.entities = new HashSet<>(entities.stream().map(Object::toString).toList());
        }
        @Override public boolean check(Player player) { return false; }
        @Override public String getDescription() { return "Энтити: " + String.join(", ", entities); }
        @Override public ConditionType getType() { return ConditionType.ENTITY; }
    }

    public static class SeasonCondition implements Condition {
        private final String season;
        public SeasonCondition(Map<String, Object> config) { this.season = (String) config.get("season"); }
        @Override public boolean check(Player player) { return true; }
        @Override public String getDescription() { return "Сезон: " + season; }
        @Override public ConditionType getType() { return ConditionType.SEASON; }
    }
}