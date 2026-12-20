package com.horizont.quests.api;

import com.horizont.quests.HorizontQuests;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public class QuestAPI {
    private final HorizontQuests plugin;

    public QuestAPI(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    public Quest getQuest(String questId) {
        return plugin.getQuestManager().getQuest(questId);
    }

    public Collection<Quest> getAllQuests() {
        return plugin.getQuestManager().getAllQuests();
    }

    public List<Quest> getAvailableQuests(Player player) {
        return plugin.getQuestManager().getAvailableQuests(player);
    }

    public List<Quest> getQuestsByCategory(Quest.QuestCategory category) {
        return plugin.getQuestManager().getQuestsByCategory(category);
    }

    public boolean canStartQuest(Player player, String questId) {
        Quest quest = getQuest(questId);
        return quest != null && quest.canStart(player);
    }

    public Quest.QuestProgress startQuest(Player player, String questId) {
        Quest quest = getQuest(questId);
        if (quest != null && quest.canStart(player)) {
            return plugin.getPlayerQuestManager().startQuest(player.getUniqueId(), quest);
        }
        return null;
    }

    public boolean completeQuest(Player player, String questId) {
        if (plugin.getPlayerQuestManager().hasActiveQuest(player.getUniqueId(), questId)) {
            plugin.getPlayerQuestManager().completeQuest(player.getUniqueId(), questId);
            return true;
        }
        return false;
    }

    public boolean abandonQuest(Player player, String questId) {
        if (plugin.getPlayerQuestManager().hasActiveQuest(player.getUniqueId(), questId)) {
            plugin.getPlayerQuestManager().abandonQuest(player.getUniqueId(), questId);
            return true;
        }
        return false;
    }

    public Quest.QuestProgress getQuestProgress(Player player, String questId) {
        return plugin.getPlayerQuestManager().getProgress(player.getUniqueId(), questId);
    }

    public List<Quest.QuestProgress> getActiveQuests(UUID playerId) {
        return plugin.getPlayerQuestManager().getActiveQuests(playerId);
    }

    public List<Quest.QuestProgress> getCompletedQuests(UUID playerId) {
        return plugin.getPlayerQuestManager().getCompletedQuests(playerId);
    }

    public int getCompletedCount(UUID playerId) {
        return plugin.getPlayerQuestManager().getCompletedCount(playerId);
    }

    public int getActiveCount(UUID playerId) {
        return plugin.getPlayerQuestManager().getActiveCount(playerId);
    }

    public boolean hasActiveQuest(UUID playerId, String questId) {
        return plugin.getPlayerQuestManager().hasActiveQuest(playerId, questId);
    }

    public boolean hasCompletedQuest(UUID playerId, String questId) {
        return plugin.getPlayerQuestManager().hasCompletedQuest(playerId, questId);
    }

    public long getCooldownRemaining(UUID playerId, String questId) {
        return plugin.getCooldownManager().getRemainingCooldown(playerId, questId);
    }

    public boolean isOnCooldown(UUID playerId, String questId) {
        return plugin.getCooldownManager().isOnCooldown(playerId, questId);
    }
}