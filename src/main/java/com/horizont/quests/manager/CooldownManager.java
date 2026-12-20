package com.horizont.quests.manager;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.util.Database;

import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class CooldownManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.CooldownManager");
    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();

    public CooldownManager(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    public void loadAll() {
        try (Connection conn = plugin.getDatabase().getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT player_uuid, quest_id, expires_at FROM quest_cooldowns WHERE expires_at > ?");
             ResultSet rs = stmt.executeQuery()) {
            
            stmt.setLong(1, Instant.now().toEpochMilli());
            while (rs.next()) {
                UUID playerId = UUID.fromString(rs.getString("player_uuid"));
                String questId = rs.getString("quest_id");
                long expiresAt = rs.getLong("expires_at");
                
                cooldowns.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>()).put(questId, expiresAt);
            }
            log.info("§aЗагружено кулдаунов: " + cooldowns.size());
        } catch (SQLException e) {
            log.severe("Ошибка загрузки кулдаунов: " + e.getMessage());
        }
    }

    public void setCooldown(UUID playerId, String questId, long cooldownSeconds) {
        if (cooldownSeconds <= 0) return;
        long expiresAt = Instant.now().plusSeconds(cooldownSeconds).toEpochMilli();
        cooldowns.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>()).put(questId, expiresAt);
        
        // Save to database async
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (Connection conn = plugin.getDatabase().getConnection();
                 PreparedStatement stmt = conn.prepareStatement(
                         "INSERT OR REPLACE INTO quest_cooldowns (player_uuid, quest_id, expires_at) VALUES (?, ?, ?)")) {
                stmt.setString(1, playerId.toString());
                stmt.setString(2, questId);
                stmt.setLong(3, expiresAt);
                stmt.executeUpdate();
            } catch (SQLException e) {
                log.severe("Ошибка сохранения кулдауна: " + e.getMessage());
            }
        });
    }

    public boolean isOnCooldown(UUID playerId, String questId) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) return false;
        
        Long expiresAt = playerCooldowns.get(questId);
        if (expiresAt == null) return false;
        
        if (Instant.now().toEpochMilli() >= expiresAt) {
            playerCooldowns.remove(questId);
            removeFromDatabase(playerId, questId);
            return false;
        }
        return true;
    }

    public long getRemainingCooldown(UUID playerId, String questId) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) return 0;
        
        Long expiresAt = playerCooldowns.get(questId);
        if (expiresAt == null) return 0;
        
        long remaining = (expiresAt - Instant.now().toEpochMilli()) / 1000;
        return Math.max(0, remaining);
    }

    public void removeCooldown(UUID playerId, String questId) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns != null) {
            playerCooldowns.remove(questId);
        }
        removeFromDatabase(playerId, questId);
    }

    private void removeFromDatabase(UUID playerId, String questId) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try (Connection conn = plugin.getDatabase().getConnection();
                 PreparedStatement stmt = conn.prepareStatement("DELETE FROM quest_cooldowns WHERE player_uuid = ? AND quest_id = ?")) {
                stmt.setString(1, playerId.toString());
                stmt.setString(2, questId);
                stmt.executeUpdate();
            } catch (SQLException e) {
                log.severe("Ошибка удаления кулдауна: " + e.getMessage());
            }
        });
    }

    public void saveAll() {
        // Cooldowns are saved async on set/remove
    }

    public Map<String, Long> getPlayerCooldowns(UUID playerId) {
        return Collections.unmodifiableMap(cooldowns.getOrDefault(playerId, Collections.emptyMap()));
    }

    public void clearExpired() {
        long now = Instant.now().toEpochMilli();
        cooldowns.forEach((playerId, questMap) -> {
            questMap.entrySet().removeIf(entry -> entry.getValue() <= now);
        });
    }
}