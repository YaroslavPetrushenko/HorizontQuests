package com.horizont.quests.listener;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Quest;
import com.horizont.quests.core.PlayerQuestManager;
import com.horizont.quests.event.QuestEventBus;
import com.horizont.quests.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.UUID;

public class QuestListener implements Listener {
    private final HorizontQuests plugin;

    public QuestListener(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Load player quest data
        plugin.getPlayerQuestManager().loadPlayerData(playerId);

        // Check for auto-accept quests
        if (plugin.getConfigManager().getBoolean("quests.auto_accept_on_enter", false)) {
            for (Quest quest : plugin.getQuestManager().getAvailableQuests(player)) {
                if (quest.getSettings().autoAccept() && quest.canStart(player)) {
                    if (!plugin.getPlayerQuestManager().hasActiveQuest(playerId, quest.getId()) &&
                            !plugin.getPlayerQuestManager().hasCompletedQuest(playerId, quest.getId())) {
                        plugin.getPlayerQuestManager().startQuest(playerId, quest);
                        MessageUtil.send(player, "quest_started", quest.getDisplayName());
                    }
                }
            }
        }

        // Fire join event
        plugin.getEventBus().post(new com.horizont.quests.api.QuestEventBus.QuestEvent.Started(player, null));
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Save player data
        plugin.getPlayerQuestManager().savePlayerData(playerId);

        // Handle abandon on quit
        if (plugin.getConfigManager().getBoolean("quests.abandon_on_quit", true)) {
            for (var progress : plugin.getPlayerQuestManager().getActiveQuests(playerId)) {
                Quest quest = plugin.getQuestManager().getQuest(progress.questId());
                if (quest != null && quest.getSettings().abandonOnQuit()) {
                    plugin.getPlayerQuestManager().abandonQuest(playerId, progress.questId());
                    MessageUtil.send(player, "quest_abandoned", quest.getDisplayName());
                }
            }
        }
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Handle abandon on death
        if (plugin.getConfigManager().getBoolean("quests.abandon_on_death", false)) {
            for (var progress : plugin.getPlayerQuestManager().getActiveQuests(playerId)) {
                Quest quest = plugin.getQuestManager().getQuest(progress.questId());
                if (quest != null && quest.getSettings().abandonOnDeath()) {
                    plugin.getPlayerQuestManager().abandonQuest(playerId, progress.questId());
                    MessageUtil.send(player, "quest_abandoned", quest.getDisplayName());
                }
            }
        }
    }
}