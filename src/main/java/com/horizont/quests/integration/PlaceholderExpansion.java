package com.horizont.quests.integration;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.core.PlayerQuestManager;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.UUID;

public class PlaceholderExpansion {
    private final HorizontQuests plugin;
    private Object expansionInstance;

    public PlaceholderExpansion(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    public void register() {
        try {
            Plugin placeholderAPI = plugin.getServer().getPluginManager().getPlugin("PlaceholderAPI");
            if (placeholderAPI == null || !placeholderAPI.isEnabled()) {
                return;
            }

            // Create expansion via reflection
            Class<?> expansionClass = Class.forName("me.clip.placeholderapi.expansion.PlaceholderExpansion");
            expansionInstance = expansionClass.getDeclaredConstructor().newInstance();
            
            // Set identifier
            expansionClass.getMethod("setIdentifier", String.class).invoke(expansionInstance, "bq");
            expansionClass.getMethod("setAuthor", String.class).invoke(expansionInstance, "Horizont Team");
            expansionClass.getMethod("setVersion", String.class).invoke(expansionInstance, "1.0.0");
            
            // Register
            Class<?> placeholderAPIClass = Class.forName("me.clip.placeholderapi.PlaceholderAPI");
            placeholderAPIClass.getMethod("registerPlaceholderHook", String.class, expansionClass).invoke(null, "bq", expansionInstance);
            
            plugin.getLogger().info("§aPlaceholderAPI интеграция зарегистрирована через reflection");
        } catch (Exception e) {
            plugin.getLogger().warning("Не удалось зарегистрировать PlaceholderAPI: " + e.getMessage());
        }
    }

    public String onPlaceholderRequest(Player player, String params) {
        if (player == null) return "";

        PlayerQuestManager pqm = plugin.getPlayerQuestManager();
        UUID playerId = player.getUniqueId();

        if (params.equals("completed")) {
            return String.valueOf(pqm.getCompletedCount(playerId));
        }
        if (params.equals("active")) {
            return String.valueOf(pqm.getActiveCount(playerId));
        }
        if (params.equals("current_quest")) {
            var active = pqm.getActiveQuests(playerId);
            if (!active.isEmpty()) {
                var quest = plugin.getQuestManager().getQuest(active.get(0).questId());
                return quest != null ? quest.getDisplayName() : "Нет";
            }
            return "Нет";
        }
        if (params.startsWith("quest_progress_")) {
            String questId = params.substring("quest_progress_".length());
            var progress = pqm.getProgress(playerId, questId);
            if (progress != null) {
                int completed = 0;
                int total = 0;
                var quest = plugin.getQuestManager().getQuest(questId);
                if (quest != null) {
                    for (var obj : quest.getObjectives()) {
                        total += obj.getRequiredAmount();
                        var objProg = progress.objectives().get(obj.getId());
                        if (objProg != null) {
                            completed += Math.min(objProg.currentAmount(), obj.getRequiredAmount());
                        }
                    }
                }
                return completed + "/" + total;
            }
            return "0/0";
        }
        if (params.startsWith("quest_status_")) {
            String questId = params.substring("quest_status_".length());
            if (pqm.hasCompletedQuest(playerId, questId)) return "completed";
            if (pqm.hasActiveQuest(playerId, questId)) return "active";
            return "available";
        }
        if (params.equals("daily_available")) {
            return String.valueOf(plugin.getQuestManager().getQuestsByCategory(
                    com.horizont.quests.api.Quest.QuestCategory.DAILY).size());
        }
        if (params.equals("weekly_available")) {
            return String.valueOf(plugin.getQuestManager().getQuestsByCategory(
                    com.horizont.quests.api.Quest.QuestCategory.WEEKLY).size());
        }
        if (params.equals("combat_available")) {
            return String.valueOf(plugin.getQuestManager().getQuestsByCategory(
                    com.horizont.quests.api.Quest.QuestCategory.COMBAT).size());
        }
        if (params.equals("economy_available")) {
            return String.valueOf(plugin.getQuestManager().getQuestsByCategory(
                    com.horizont.quests.api.Quest.QuestCategory.ECONOMY).size());
        }
        if (params.equals("event_available")) {
            return String.valueOf(plugin.getQuestManager().getQuestsByCategory(
                    com.horizont.quests.api.Quest.QuestCategory.EVENT).size());
        }
        if (params.equals("nation_available")) {
            return String.valueOf(plugin.getQuestManager().getQuestsByCategory(
                    com.horizont.quests.api.Quest.QuestCategory.NATION).size());
        }
        if (params.equals("reputation")) {
            return "0";
        }
        if (params.startsWith("cooldown_")) {
            String questId = params.substring("cooldown_".length());
            long remaining = plugin.getCooldownManager().getRemainingCooldown(playerId, questId);
            if (remaining > 0) {
                long d = remaining / 86400;
                long h = (remaining % 86400) / 3600;
                long m = (remaining % 3600) / 60;
                long s = remaining % 60;
                if (d > 0) return d + "д " + h + "ч";
                if (h > 0) return h + "ч " + m + "м";
                if (m > 0) return m + "м " + s + "с";
                return s + "с";
            }
            return "Готов";
        }
        return null;
    }
}