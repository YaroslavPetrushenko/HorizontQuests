package com.horizont.quests.core;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Quest;
import com.horizont.quests.api.Quest.QuestProgress;
import com.horizont.quests.api.Quest.QuestStatus;
import com.horizont.quests.api.Quest.ObjectiveProgress;

import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class PlayerQuestManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.PlayerQuestManager");
    private final Map<UUID, Map<String, QuestProgress>> playerQuests = new ConcurrentHashMap<>();

    public PlayerQuestManager(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    public QuestProgress startQuest(UUID playerId, Quest quest) {
        QuestProgress progress = quest.start(getPlayer(playerId));
        playerQuests.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>()).put(quest.getId(), progress);
        return progress;
    }

    public QuestProgress getProgress(UUID playerId, String questId) {
        return playerQuests.getOrDefault(playerId, Collections.emptyMap()).get(questId);
    }

    public Map<String, QuestProgress> getAllProgress(UUID playerId) {
        return Collections.unmodifiableMap(playerQuests.getOrDefault(playerId, Collections.emptyMap()));
    }

    public List<QuestProgress> getActiveQuests(UUID playerId) {
        List<QuestProgress> active = new ArrayList<>();
        for (QuestProgress p : playerQuests.getOrDefault(playerId, Collections.emptyMap()).values()) {
            if (p.status() == QuestStatus.IN_PROGRESS) active.add(p);
        }
        return active;
    }

    public List<QuestProgress> getCompletedQuests(UUID playerId) {
        List<QuestProgress> completed = new ArrayList<>();
        for (QuestProgress p : playerQuests.getOrDefault(playerId, Collections.emptyMap()).values()) {
            if (p.status() == QuestStatus.COMPLETED) completed.add(p);
        }
        return completed;
    }

    public void updateObjectiveProgress(UUID playerId, String questId, String objectiveId, int amount) {
        Map<String, QuestProgress> quests = playerQuests.get(playerId);
        if (quests == null) return;
        QuestProgress progress = quests.get(questId);
        if (progress == null) return;

        Map<String, ObjectiveProgress> objectives = new HashMap<>(progress.objectives());
        ObjectiveProgress objProg = objectives.get(objectiveId);
        if (objProg == null || objProg.completed()) return;

        int newAmount = Math.min(objProg.currentAmount() + amount, 
                plugin.getQuestManager().getQuest(questId).getObjectives().stream()
                        .filter(o -> o.getId().equals(objectiveId))
                        .findFirst()
                        .map(o -> o.getRequiredAmount())
                        .orElse(amount));

        objectives.put(objectiveId, new ObjectiveProgress(
                objectiveId, newAmount, newAmount >= objProg.currentAmount() + amount, 
                objProg.startedAt(), newAmount >= objProg.currentAmount() + amount ? Instant.now() : null
        ));

        QuestProgress newProgress = new QuestProgress(
                progress.questId(), progress.player(), objectives, progress.status(), 
                progress.startedAt(), progress.completedAt(), progress.progressData()
        );
        quests.put(questId, newProgress);

        // Check if all objectives complete
        boolean allComplete = objectives.values().stream().allMatch(ObjectiveProgress::completed);
        if (allComplete && progress.status() == QuestStatus.IN_PROGRESS) {
            completeQuest(playerId, questId);
        }
    }

    public void completeQuest(UUID playerId, String questId) {
        Map<String, QuestProgress> quests = playerQuests.get(playerId);
        if (quests == null) return;
        QuestProgress progress = quests.get(questId);
        if (progress == null) return;

        Quest quest = plugin.getQuestManager().getQuest(questId);
        if (quest == null) return;

        org.bukkit.entity.Player player = getPlayer(playerId);
        if (player != null) {
            quest.complete(player);
        }

        QuestProgress newProgress = new QuestProgress(
                progress.questId(), progress.player(), progress.objectives(), QuestStatus.COMPLETED,
                progress.startedAt(), Instant.now(), progress.progressData()
        );
        quests.put(questId, newProgress);

        // Handle cooldown
        plugin.getCooldownManager().setCooldown(playerId, questId, quest.getCooldown());
    }

    public void abandonQuest(UUID playerId, String questId) {
        Map<String, QuestProgress> quests = playerQuests.get(playerId);
        if (quests == null) return;
        QuestProgress progress = quests.remove(questId);
        if (progress != null) {
            Quest quest = plugin.getQuestManager().getQuest(questId);
            if (quest != null) {
                org.bukkit.entity.Player player = getPlayer(playerId);
                if (player != null) quest.abandon(player);
            }
        }
    }

    public boolean hasActiveQuest(UUID playerId, String questId) {
        QuestProgress p = getProgress(playerId, questId);
        return p != null && p.status() == QuestStatus.IN_PROGRESS;
    }

    public boolean hasCompletedQuest(UUID playerId, String questId) {
        QuestProgress p = getProgress(playerId, questId);
        return p != null && p.status() == QuestStatus.COMPLETED;
    }

    public int getCompletedCount(UUID playerId) {
        return (int) getCompletedQuests(playerId).size();
    }

    public int getActiveCount(UUID playerId) {
        return getActiveQuests(playerId).size();
    }

    private org.bukkit.entity.Player getPlayer(UUID playerId) {
        return plugin.getServer().getPlayer(playerId);
    }

    public void savePlayerData(UUID playerId) {
        Map<String, QuestProgress> quests = playerQuests.get(playerId);
        if (quests == null || quests.isEmpty()) return;

        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (Connection conn = plugin.getDatabase().getConnection()) {
                conn.setAutoCommit(false);
                try (PreparedStatement stmt = conn.prepareStatement(
                        "INSERT OR REPLACE INTO player_quests (player_uuid, quest_id, status, started_at, completed_at, progress_data) VALUES (?, ?, ?, ?, ?, ?)")) {
                    
                    for (var entry : quests.entrySet()) {
                        String questId = entry.getKey();
                        QuestProgress progress = entry.getValue();
                        
                        stmt.setString(1, playerId.toString());
                        stmt.setString(2, questId);
                        stmt.setString(3, progress.status().name());
                        stmt.setString(4, progress.startedAt().toString());
                        stmt.setString(5, progress.completedAt() != null ? progress.completedAt().toString() : null);
                        
                        String progressJson = new com.google.gson.Gson().toJson(progress.objectives());
                        stmt.setString(6, progressJson);
                        
                        stmt.addBatch();
                    }
                    stmt.executeBatch();
                    conn.commit();
                }
            } catch (SQLException e) {
                log.severe("Ошибка сохранения данных игрока " + playerId + ": " + e.getMessage());
            }
        });
    }

    public void loadPlayerData(UUID playerId) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (Connection conn = plugin.getDatabase().getConnection();
                 PreparedStatement stmt = conn.prepareStatement("SELECT * FROM player_quests WHERE player_uuid = ?")) {
                stmt.setString(1, playerId.toString());
                try (ResultSet rs = stmt.executeQuery()) {
                    Map<String, QuestProgress> quests = new ConcurrentHashMap<>();
                    com.google.gson.Gson gson = new com.google.gson.Gson();
                    
                    while (rs.next()) {
                        String questId = rs.getString("quest_id");
                        Quest quest = plugin.getQuestManager().getQuest(questId);
                        if (quest == null) continue;

                        Quest.QuestStatus status = 
                                Quest.QuestStatus.valueOf(rs.getString("status"));
                        Instant startedAt = Instant.parse(rs.getString("started_at"));
                        Instant completedAt = rs.getString("completed_at") != null 
                                ? Instant.parse(rs.getString("completed_at")) : null;
                        
                        String progressJson = rs.getString("progress_data");
                        @SuppressWarnings("unchecked")
                        Map<String, ObjectiveProgress> objectives = 
                                gson.fromJson(progressJson, Map.class);

                        QuestProgress progress = new QuestProgress(
                                questId, playerId, objectives, status, startedAt, completedAt, new HashMap<>()
                        );
                        quests.put(questId, progress);
                    }
                    
                    if (!quests.isEmpty()) {
                        playerQuests.put(playerId, quests);
                    }
                }
            } catch (SQLException e) {
                log.severe("Ошибка загрузки данных игрока " + playerId + ": " + e.getMessage());
            }
        });
    }

    public void saveAll() {
        for (UUID playerId : playerQuests.keySet()) {
            savePlayerData(playerId);
        }
    }

    public void loadAll() {
        // Load all from database on startup
    }
}