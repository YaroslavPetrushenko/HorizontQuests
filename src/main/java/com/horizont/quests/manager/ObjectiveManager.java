package com.horizont.quests.manager;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Objective;
import com.horizont.quests.api.Objective.ObjectiveType;
import com.horizont.quests.api.Condition;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class ObjectiveManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.ObjectiveManager");
    private final Map<ObjectiveType, ObjectiveFactory<?>> factories = new ConcurrentHashMap<>();

    public ObjectiveManager(HorizontQuests plugin) {
        this.plugin = plugin;
        registerDefaultFactories();
    }

    private void registerDefaultFactories() {
        factories.put(ObjectiveType.KILL, new KillObjective.Factory());
        factories.put(ObjectiveType.COLLECT, new CollectObjective.Factory());
        factories.put(ObjectiveType.DELIVER, new DeliverObjective.Factory());
        factories.put(ObjectiveType.REACH, new ReachObjective.Factory());
        factories.put(ObjectiveType.INTERACT, new InteractObjective.Factory());
        factories.put(ObjectiveType.CRAFT, new CraftObjective.Factory());
        factories.put(ObjectiveType.BREAK, new BreakObjective.Factory());
        factories.put(ObjectiveType.PLACE, new PlaceObjective.Factory());
        factories.put(ObjectiveType.SURVIVE, new SurviveObjective.Factory());
        factories.put(ObjectiveType.DISCOVER, new DiscoverObjective.Factory());
        factories.put(ObjectiveType.TRADE, new TradeObjective.Factory());
        factories.put(ObjectiveType.SURVIVE_COMBAT, new SurviveCombatObjective.Factory());
    }

    public Objective buildObjective(String id, Map<String, Object> config) {
        String typeStr = (String) config.getOrDefault("type", "CUSTOM");
        ObjectiveType type = ObjectiveType.fromString(typeStr);
        
        @SuppressWarnings("unchecked")
        ObjectiveFactory<Objective> factory = (ObjectiveFactory<Objective>) factories.get(type);
        if (factory == null) {
            log.warning("Неизвестный тип цели: " + typeStr);
            return null;
        }

        try {
            return factory.create(id, config);
        } catch (Exception e) {
            log.severe("Ошибка создания цели " + id + ": " + e.getMessage());
            return null;
        }
    }

    public void registerFactory(ObjectiveType type, ObjectiveFactory<?> factory) {
        factories.put(type, factory);
    }

    public interface ObjectiveFactory<T extends Objective> {
        T create(String id, Map<String, Object> config);
    }

    // Base abstract class to reduce duplication
    private abstract static class BaseObjective implements Objective {
        protected final String id;
        protected final String name;
        protected final int requiredAmount;
        protected final boolean notifyProgress;
        protected final boolean notifyComplete;
        protected final String notifyStart;
        protected final String notifyProgressMsg;
        protected final String notifyCompleteMsg;
        protected final List<com.horizont.quests.api.Condition> conditions;
        protected final DisplayInfo displayInfo;

        protected BaseObjective(String id, Map<String, Object> config, String defaultName, String defaultIcon, 
                               String defaultNotifyStart, String defaultNotifyProgress, String defaultNotifyComplete) {
            this.id = id;
            this.name = (String) config.getOrDefault("name", defaultName);
            this.requiredAmount = ((Number) config.getOrDefault("amount", 1)).intValue();
            this.notifyProgress = (boolean) config.getOrDefault("notify_progress", true);
            this.notifyComplete = (boolean) config.getOrDefault("notify_complete", true);
            this.notifyStart = (String) config.getOrDefault("notify_start", defaultNotifyStart);
            this.notifyProgressMsg = (String) config.getOrDefault("notify_progress_msg", defaultNotifyProgress);
            this.notifyCompleteMsg = (String) config.getOrDefault("notify_complete", defaultNotifyComplete);
            this.conditions = new ArrayList<>();
            
            Map<?, ?> display = (Map<?, ?>) config.get("display");
            String icon = defaultIcon;
            String displayName = name;
            String desc = defaultName;
            if (display != null) {
                Object iconObj = display.get("icon");
                if (iconObj instanceof String s) icon = s;
                Object nameObj = display.get("name");
                if (nameObj instanceof String s) displayName = s;
                Object descObj = display.get("description");
                if (descObj instanceof String s) desc = s;
            }
            this.displayInfo = new DisplayInfo(icon, displayName, desc);
        }

        @Override public String getId() { return id; }
        @Override public String getName() { return name; }
        @Override public int getRequiredAmount() { return requiredAmount; }
        @Override public boolean isNotifyProgress() { return notifyProgress; }
        @Override public boolean isNotifyComplete() { return notifyComplete; }
        @Override public String getNotifyStart() { return notifyStart; }
        @Override public String getNotifyProgress() { return notifyProgressMsg; }
        @Override public String getNotifyComplete() { return notifyCompleteMsg; }
        @Override public List<com.horizont.quests.api.Condition> getConditions() { return conditions; }
        @Override public DisplayInfo getDisplayInfo() { return displayInfo; }
        @Override public int checkProgress(Player player, Event event) { return 0; }
        @Override public boolean isComplete(Player player) { return false; }
        @Override public void onStart(Player player) {}
        @Override public void onProgress(Player player, int amount) {}
        @Override public void onComplete(Player player) {}
    }

    // ==================== KILL OBJECTIVE ====================
    public static class KillObjective extends BaseObjective {
        private final String targetEntity;

        public KillObjective(String id, Map<String, Object> config) {
            super(id, config, "Убить " + config.get("target"), "DIAMOND_SWORD",
                    "§c§l[Охота] §r§7Начните охоту!", "§7Прогресс: %current%/%required%", "§a§l[Выполнено] §r§7Охота завершена!");
            this.targetEntity = (String) config.get("target");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.KILL; }
        @Override public Object getTarget() { return targetEntity; }

        public static class Factory implements ObjectiveFactory<KillObjective> {
            @Override public KillObjective create(String id, Map<String, Object> config) {
                return new KillObjective(id, config);
            }
        }
    }

    // ==================== COLLECT OBJECTIVE ====================
    public static class CollectObjective extends BaseObjective {
        private final String targetItem;

        public CollectObjective(String id, Map<String, Object> config) {
            super(id, config, "Собрать " + config.get("target"), "CHEST",
                    "§e§l[Сбор] §r§7Соберите предметы!", "§7Собрано: %current%/%required%", "§a§l[Готово] §r§7Все предметы собраны!");
            this.targetItem = (String) config.get("target");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.COLLECT; }
        @Override public Object getTarget() { return targetItem; }

        public static class Factory implements ObjectiveFactory<CollectObjective> {
            @Override public CollectObjective create(String id, Map<String, Object> config) {
                return new CollectObjective(id, config);
            }
        }
    }

    // ==================== DELIVER OBJECTIVE ====================
    public static class DeliverObjective extends BaseObjective {
        private final String targetItem;
        private final String targetNpc;

        public DeliverObjective(String id, Map<String, Object> config) {
            super(id, config, "Доставить " + config.get("target"), "GOLD_INGOT",
                    "§e§l[Доставка] §r§7Доставить предметы!", "§7Доставлено: %current%/%required%", "§a§l[Доставлено] §r§7Заказ выполнен!");
            this.targetItem = (String) config.get("target");
            this.targetNpc = (String) config.getOrDefault("npc", "");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.DELIVER; }
        @Override public Object getTarget() { return Map.of("item", targetItem, "npc", targetNpc); }

        public static class Factory implements ObjectiveFactory<DeliverObjective> {
            @Override public DeliverObjective create(String id, Map<String, Object> config) {
                return new DeliverObjective(id, config);
            }
        }
    }

    // ==================== REACH OBJECTIVE ====================
    public static class ReachObjective extends BaseObjective {
        private final String targetType;
        private final String targetValue;

        public ReachObjective(String id, Map<String, Object> config) {
            super(id, config, "Добиться " + config.get("target"), "COMPASS",
                    "§b§l[Путешествие] §r§7Найдите цель!", "§7Близость: %current%/%required%", "§a§l[Найдено] §r§7Вы достигли цели!");
            this.targetType = (String) config.getOrDefault("target_type", "biome");
            this.targetValue = (String) config.get("target");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.REACH; }
        @Override public Object getTarget() { return Map.of("type", targetType, "value", targetValue); }

        public static class Factory implements ObjectiveFactory<ReachObjective> {
            @Override public ReachObjective create(String id, Map<String, Object> config) {
                return new ReachObjective(id, config);
            }
        }
    }

    // ==================== INTERACT OBJECTIVE ====================
    public static class InteractObjective extends BaseObjective {
        private final String target;

        public InteractObjective(String id, Map<String, Object> config) {
            super(id, config, "Взаимодействие с " + config.get("target"), "NAME_TAG",
                    "§b§l[Взаимодействие] §r§7Поговорите с NPC!", "§7Прогресс: %current%/%required%", "§a§l[Готово] §r§7Взаимодействие завершено!");
            this.target = (String) config.get("target");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.INTERACT; }
        @Override public Object getTarget() { return target; }

        public static class Factory implements ObjectiveFactory<InteractObjective> {
            @Override public InteractObjective create(String id, Map<String, Object> config) {
                return new InteractObjective(id, config);
            }
        }
    }

    // ==================== CRAFT OBJECTIVE ====================
    public static class CraftObjective extends BaseObjective {
        private final String targetItem;

        public CraftObjective(String id, Map<String, Object> config) {
            super(id, config, "Скрафтить " + config.get("target"), "CRAFTING_TABLE",
                    "§e§l[Крафт] §r§7Создайте предмет!", "§7Скрафчено: %current%/%required%", "§a§l[Готово] §r§7Предметы созданы!");
            this.targetItem = (String) config.get("target");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.CRAFT; }
        @Override public Object getTarget() { return targetItem; }

        public static class Factory implements ObjectiveFactory<CraftObjective> {
            @Override public CraftObjective create(String id, Map<String, Object> config) {
                return new CraftObjective(id, config);
            }
        }
    }

    // ==================== BREAK OBJECTIVE ====================
    public static class BreakObjective extends BaseObjective {
        private final String targetBlock;

        public BreakObjective(String id, Map<String, Object> config) {
            super(id, config, "Сломать " + config.get("target"), "DIAMOND_PICKAXE",
                    "§c§l[Добыча] §r§7Сломайте блоки!", "§7Сломано: %current%/%required%", "§a§l[Готово] §r§7Все блоки сломаны!");
            this.targetBlock = (String) config.get("target");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.BREAK; }
        @Override public Object getTarget() { return targetBlock; }

        public static class Factory implements ObjectiveFactory<BreakObjective> {
            @Override public BreakObjective create(String id, Map<String, Object> config) {
                return new BreakObjective(id, config);
            }
        }
    }

    // ==================== PLACE OBJECTIVE ====================
    public static class PlaceObjective extends BaseObjective {
        private final String targetBlock;

        public PlaceObjective(String id, Map<String, Object> config) {
            super(id, config, "Поставить " + config.get("target"), "BRICKS",
                    "§e§l[Строительство] §r§7Поставьте блоки!", "§7Поставлено: %current%/%required%", "§a§l[Готово] §r§7Строительство завершено!");
            this.targetBlock = (String) config.get("target");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.PLACE; }
        @Override public Object getTarget() { return targetBlock; }

        public static class Factory implements ObjectiveFactory<PlaceObjective> {
            @Override public PlaceObjective create(String id, Map<String, Object> config) {
                return new PlaceObjective(id, config);
            }
        }
    }

    // ==================== SURVIVE OBJECTIVE ====================
    public static class SurviveObjective extends BaseObjective {
        private final int timeTicks;
        private final String biome;

        public SurviveObjective(String id, Map<String, Object> config) {
            super(id, config, "Выжить " + config.get("time") + " сек", "SNOWBALL",
                    "§c§l[Выживание] §r§7Выживите!", "§7Времени осталось: %remaining% сек", "§a§l[Выжил] §r§7Вы выжили!");
            this.timeTicks = ((Number) config.getOrDefault("time", 600)).intValue() * 20;
            this.biome = (String) config.getOrDefault("biome", "");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.SURVIVE; }
        @Override public int getRequiredAmount() { return timeTicks; }
        @Override public Object getTarget() { return Map.of("time", timeTicks, "biome", biome); }

        public static class Factory implements ObjectiveFactory<SurviveObjective> {
            @Override public SurviveObjective create(String id, Map<String, Object> config) {
                return new SurviveObjective(id, config);
            }
        }
    }

    // ==================== DISCOVER OBJECTIVE ====================
    public static class DiscoverObjective extends BaseObjective {
        private final String targetStructure;

        public DiscoverObjective(String id, Map<String, Object> config) {
            super(id, config, "Найти " + config.get("target"), "MAP",
                    "§b§l[Исследование] §r§7Найдите структуру!", "§7Прогресс: %current%/%required%", "§a§l[Найдено] §r§7Структура обнаружена!");
            this.targetStructure = (String) config.get("target");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.DISCOVER; }
        @Override public Object getTarget() { return targetStructure; }

        public static class Factory implements ObjectiveFactory<DiscoverObjective> {
            @Override public DiscoverObjective create(String id, Map<String, Object> config) {
                return new DiscoverObjective(id, config);
            }
        }
    }

    // ==================== TRADE OBJECTIVE ====================
    public static class TradeObjective extends BaseObjective {
        private final String targetNpc;
        private final String targetItem;

        public TradeObjective(String id, Map<String, Object> config) {
            super(id, config, "Торговля с " + config.get("npc"), "EMERALD",
                    "§e§l[Торговля] §r§7Купите/продайте!", "§7Прогресс: %current%/%required%", "§a§l[Сделка] §r§7Торговля завершена!");
            this.targetNpc = (String) config.get("npc");
            this.targetItem = (String) config.get("item");
        }

        @Override public ObjectiveType getType() { return ObjectiveType.TRADE; }
        @Override public Object getTarget() { return Map.of("npc", targetNpc, "item", targetItem); }

        public static class Factory implements ObjectiveFactory<TradeObjective> {
            @Override public TradeObjective create(String id, Map<String, Object> config) {
                return new TradeObjective(id, config);
            }
        }
    }

    // ==================== SURVIVE COMBAT OBJECTIVE ====================
    public static class SurviveCombatObjective extends BaseObjective {
        private final int timeTicks;

        public SurviveCombatObjective(String id, Map<String, Object> config) {
            super(id, config, "Выжить в бою " + config.get("time") + " сек", "DIAMOND_SWORD",
                    "§c§l[Бой] §r§7Выживите в бою!", "§7В бою: %remaining% сек", "§a§l[Победа] §r§7Вы выжили в бою!");
            this.timeTicks = ((Number) config.getOrDefault("time", 300)).intValue() * 20;
        }

        @Override public ObjectiveType getType() { return ObjectiveType.SURVIVE_COMBAT; }
        @Override public int getRequiredAmount() { return timeTicks; }
        @Override public Object getTarget() { return timeTicks; }

        public static class Factory implements ObjectiveFactory<SurviveCombatObjective> {
            @Override public SurviveCombatObjective create(String id, Map<String, Object> config) {
                return new SurviveCombatObjective(id, config);
            }
        }
    }
}