package com.horizont.quests.api;

import com.horizont.quests.api.Quest;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

public interface Reward {
    void grant(Player player, RewardContext context);
    String getDescription();
    RewardType getType();

    enum RewardType {
        MONEY("MONEY", "Деньги (Vault)"),
        ITEM("ITEM", "Предмет"),
        EXPERIENCE("EXPERIENCE", "Опыт"),
        ITEM_CUSTOM("ITEM_CUSTOM", "Кастомный предмет с NBT"),
        COMMAND("COMMAND", "Команда от игрока"),
        PERMISSION("PERMISSION", "Пермишен (LuckPerms)"),
        REPUTATION("REPUTATION", "Репутация фракции"),
        TOWNY_CLAIM("TOWNY_CLAIM", "Чанки для города"),
        TOWNY_NATION_REP("TOWNY_NATION_REP", "Репутация нации"),
        CUSTOM_COMMAND("CUSTOM_COMMAND", "Кастомная команда"),
        ITEM_CUSTOM_NBT("ITEM_CUSTOM_NBT", "Кастомный NBT"),
        CUSTOM_COMMAND_CONSOLE("CUSTOM_COMMAND_CONSOLE", "Консольная команда");

        private final String id;
        private final String description;

        RewardType(String id, String description) {
            this.id = id;
            this.description = description;
        }

        public String getId() { return id; }
        public String getDescription() { return description; }

        public static RewardType fromString(String str) {
            for (RewardType type : values()) {
                if (type.id.equalsIgnoreCase(str)) return type;
            }
            return ITEM;
        }
    }

    record RewardContext(
            Player player,
            Quest quest,
            Map<String, Object> data
    ) {}
}