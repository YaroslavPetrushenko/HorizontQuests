package com.horizont.quests.api;

import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.inventory.ItemStack;

public interface Objective {
    String getId();
    String getName();
    ObjectiveType getType();
    int getRequiredAmount();
    Object getTarget();
    boolean isNotifyProgress();
    boolean isNotifyComplete();
    String getNotifyStart();
    String getNotifyProgress();
    String getNotifyComplete();
    java.util.List<Condition> getConditions();
    DisplayInfo getDisplayInfo();

    int checkProgress(Player player, Event event);
    boolean isComplete(Player player);
    void onStart(Player player);
    void onProgress(Player player, int amount);
    void onComplete(Player player);

    enum ObjectiveType {
        KILL("KILL", "Убить энтити"),
        COLLECT("COLLECT", "Собрать предметы"),
        DELIVER("DELIVER", "Доставить предмет"),
        REACH("REACH", "Добиться координат/биома"),
        INTERACT("INTERACT", "Взаимодействие"),
        CRAFT("CRAFT", "Скрафтить предмет"),
        BREAK("BREAK", "Сломать блоки"),
        PLACE("PLACE", "Поставить блок"),
        SURVIVE("SURVIVE", "Выжить время/в биоме"),
        DISCOVER("DISCOVER", "Найти структуру/локацию"),
        TRADE("TRADE", "Торговля"),
        SURVIVE_COMBAT("SURVIVE_COMBAT", "Выжить в бою"),
        CUSTOM("CUSTOM", "Кастомная цель");

        private final String id;
        private final String description;

        ObjectiveType(String id, String description) {
            this.id = id;
            this.description = description;
        }

        public String getId() { return id; }
        public String getDescription() { return description; }

        public static ObjectiveType fromString(String str) {
            for (ObjectiveType type : values()) {
                if (type.id.equalsIgnoreCase(str)) return type;
            }
            return CUSTOM;
        }
    }

    record DisplayInfo(
            String iconMaterial,
            String name,
            String description
    ) {}
}