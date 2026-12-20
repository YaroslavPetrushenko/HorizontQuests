package com.horizont.quests.api;

import org.bukkit.entity.Player;

public interface Condition {
    boolean check(Player player);
    String getDescription();
    ConditionType getType();

    enum ConditionType {
        PERMISSION("PERMISSION", "Пермишен"),
        LEVEL_MIN("LEVEL_MIN", "Мин. уровень"),
        LEVEL_MAX("LEVEL_MAX", "Макс. уровень"),
        PERMISSION_GROUP("PERMISSION_GROUP", "Группа пермишенов"),
        TOWNY_TOWN("TOWNY_TOWN", "Город (Towny)"),
        TOWNY_NATION("TOWNY_NATION", "Нация (Towny)"),
        QUEST_COMPLETED("QUEST_COMPLETED", "Квест завершён"),
        QUEST_NOT_ACTIVE("QUEST_NOT_ACTIVE", "Квест не активен"),
        TIME_PLAYED_MIN("TIME_PLAYED_MIN", "Время игры"),
        WORLD("WORLD", "Мир"),
        BIOME("BIOME", "Биом"),
        DIMENSION("DIMENSION", "Измерение"),
        TIME_OF_DAY("TIME_OF_DAY", "Время суток"),
        TIME_OF_DAY_RANGE("TIME_OF_DAY_RANGE", "Диапазон времени"),
        WEATHER("WEATHER", "Погода"),
        SEASON("SEASON", "Сезон"),
        TEMPERATURE("TEMPERATURE", "Температура"),
        BLOCK("BLOCK", "Блок"),
        ENTITY("ENTITY", "Энтити"),
        CUSTOM("CUSTOM", "Кастомное условие");

        private final String id;
        private final String description;

        ConditionType(String id, String description) {
            this.id = id;
            this.description = description;
        }

        public String getId() { return id; }
        public String getDescription() { return description; }

        public static ConditionType fromString(String str) {
            for (ConditionType type : values()) {
                if (type.id.equalsIgnoreCase(str)) return type;
            }
            return CUSTOM;
        }
    }
}