package com.horizont.quests.api;

import com.horizont.quests.manager.ObjectiveManager;
import com.horizont.quests.manager.ConditionManager;
import com.horizont.quests.reward.RewardContainer;
import com.horizont.quests.api.QuestEventBus;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface Quest {
    String getId();
    String getName();
    String getDisplayName();
    String getDescription();
    QuestCategory getCategory();
    QuestDifficulty getDifficulty();
    int getDifficultyLevel();
    long getCooldown();
    int getMaxCompletions();
    boolean isPartyAllowed();
    int getMinPlayers();
    int getMaxPlayers();
    List<com.horizont.quests.api.Objective> getObjectives();
    RewardContainer getRewards();
    List<com.horizont.quests.api.Condition> getConditions();
    QuestSettings getSettings();
    ItemStack getDisplayIcon();

    boolean canStart(Player player);
    QuestProgress start(Player player);
    List<Reward> complete(Player player);
    void abandon(Player player);

    enum QuestCategory {
        MAIN("main", "§b§lСюжетные", "END_CRYSTAL"),
        DAILY("daily", "§e§lЕжедневные", "SUNFLOWER"),
        WEEKLY("weekly", "§d§lЕженедельные", "END_CRYSTAL"),
        EVENT("event", "§b§lСобытийные", "SNOWBALL"),
        COMBAT("combat", "§c§lБойцовые", "DIAMOND_SWORD"),
        ECONOMY("economy", "§e§lЭкономические", "GOLD_INGOT"),
        NATION("nation", "§d§lНациональные", "BANNER"),
        TOWN("town", "§6§lГородские", "BANNER");

        private final String id;
        private final String displayName;
        private final String iconMaterial;

        QuestCategory(String id, String displayName, String iconMaterial) {
            this.id = id;
            this.displayName = displayName;
            this.iconMaterial = iconMaterial;
        }

        public String getId() { return id; }
        public String getDisplayName() { return displayName; }
        public String getIconMaterial() { return iconMaterial; }

        public static QuestCategory fromId(String id) {
            for (QuestCategory cat : values()) {
                if (cat.id.equalsIgnoreCase(id)) return cat;
            }
            return MAIN;
        }
    }

    enum QuestDifficulty {
        EASY("§a§lЛёгко", 1),
        NORMAL("§e§lНормально", 2),
        HARD("§c§lСложно", 3),
        EXTREME("§4§lЭкстремально", 4);

        private final String displayName;
        private final int level;

        QuestDifficulty(String displayName, int level) {
            this.displayName = displayName;
            this.level = level;
        }

        public String getDisplayName() { return displayName; }
        public int getLevel() { return level; }
    }

    enum QuestStatus {
        NOT_STARTED,
        IN_PROGRESS,
        COMPLETED,
        FAILED,
        ABANDONED,
        ON_COOLDOWN
    }

    record QuestSettings(
            boolean autoAccept,
            boolean shareProgress,
            boolean abandonOnDeath,
            boolean abandonOnQuit,
            boolean showInCompass,
            boolean showParticles,
            boolean showOnMap,
            boolean announceStart,
            boolean announceComplete,
            boolean showInQuestBook
    ) {}

    record QuestProgress(
            String questId,
            UUID player,
            java.util.Map<String, ObjectiveProgress> objectives,
            QuestStatus status,
            Instant startedAt,
            Instant completedAt,
            java.util.Map<String, Object> progressData
    ) {}

    record ObjectiveProgress(
            String objectiveId,
            int currentAmount,
            boolean completed,
            Instant startedAt,
            Instant completedAt
    ) {}
}