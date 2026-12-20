package com.horizont.quests.core;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Quest;
import com.horizont.quests.api.Quest.QuestCategory;
import com.horizont.quests.api.Quest.QuestDifficulty;
import com.horizont.quests.api.Quest.QuestSettings;
import com.horizont.quests.api.Quest.QuestStatus;
import com.horizont.quests.api.Objective;
import com.horizont.quests.api.Condition;
import com.horizont.quests.api.Reward;
import com.horizont.quests.manager.ObjectiveManager;
import com.horizont.quests.manager.ConditionManager;
import com.horizont.quests.reward.RewardContainer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class QuestManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.QuestManager");
    private final Map<String, Quest> quests = new ConcurrentHashMap<>();
    private final Map<QuestCategory, List<Quest>> questsByCategory = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> questConfigs = new ConcurrentHashMap<>();

    public QuestManager(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    public void registerQuest(Quest quest) {
        quests.put(quest.getId(), quest);
        questsByCategory.computeIfAbsent(quest.getCategory(), k -> Collections.synchronizedList(new ArrayList<>())).add(quest);
        log.info("§aЗарегистрирован квест: " + quest.getId() + " (" + quest.getCategory().getDisplayName() + ")");
    }

    public void unregisterQuest(String questId) {
        Quest quest = quests.remove(questId);
        if (quest != null) {
            questsByCategory.getOrDefault(quest.getCategory(), Collections.emptyList()).remove(quest);
            log.info("§cУдалён квест: " + questId);
        }
    }

    public Quest getQuest(String questId) {
        return quests.get(questId);
    }

    public Collection<Quest> getAllQuests() {
        return Collections.unmodifiableCollection(quests.values());
    }

    public List<Quest> getQuestsByCategory(QuestCategory category) {
        return questsByCategory.getOrDefault(category, Collections.emptyList());
    }

    public List<Quest> getAvailableQuests(org.bukkit.entity.Player player) {
        List<Quest> available = new ArrayList<>();
        for (Quest quest : quests.values()) {
            if (quest.canStart(player)) {
                available.add(quest);
            }
        }
        return available;
    }

    public void saveAll() {
        log.fine("Сохранение состояний квестов...");
    }

    public void loadAll() {
        log.fine("Загрузка состояний квестов...");
    }

    public Map<String, Map<String, Object>> getQuestConfigs() {
        return questConfigs;
    }

    public void setQuestConfig(String questId, Map<String, Object> config) {
        questConfigs.put(questId, config);
    }

    public Quest buildQuestFromConfig(String questId, Map<String, Object> config) {
        String id = (String) config.getOrDefault("id", questId);
        String name = (String) config.get("name");
        String displayName = (String) config.getOrDefault("display_name", name);
        String description = (String) config.getOrDefault("description", "");
        String categoryStr = (String) config.getOrDefault("category", "main");
        String difficultyStr = (String) config.getOrDefault("difficulty", "NORMAL");
        int difficultyLevel = ((Number) config.getOrDefault("difficulty_level", 1)).intValue();
        long cooldown = ((Number) config.getOrDefault("cooldown", 86400)).longValue();
        int maxCompletions = ((Number) config.getOrDefault("max_completions", 1)).intValue();
        boolean partyAllowed = (boolean) config.getOrDefault("party_allowed", false);
        int minPlayers = ((Number) config.getOrDefault("min_players", 1)).intValue();
        int maxPlayers = ((Number) config.getOrDefault("max_players", 1)).intValue();

        QuestCategory category = QuestCategory.fromId(categoryStr);
        QuestDifficulty difficulty = QuestDifficulty.valueOf(difficultyStr.toUpperCase());

        // Parse objectives
        List<Objective> objectives = new ArrayList<>();
        Map<String, Object> objConfig = (Map<String, Object>) config.get("objectives");
        if (objConfig != null) {
            for (Map.Entry<String, Object> entry : objConfig.entrySet()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> objData = (Map<String, Object>) entry.getValue();
                Objective obj = plugin.getObjectiveManager().buildObjective(entry.getKey(), objData);
                if (obj != null) objectives.add(obj);
            }
        }

        // Parse rewards
        RewardContainer rewards = plugin.getRewardManager().buildRewards((Map<String, Object>) config.get("rewards"));

        // Parse conditions
        List<Condition> conditions = new ArrayList<>();
        List<?> condList = (List<?>) config.get("conditions");
        if (condList != null) {
            for (Object o : condList) {
                @SuppressWarnings("unchecked")
                Map<String, Object> condData = (Map<String, Object>) o;
                Condition cond = plugin.getConditionManager().buildCondition(condData);
                if (cond != null) conditions.add(cond);
            }
        }

        // Parse settings
        Map<String, Object> settingsMap = (Map<String, Object>) config.get("settings");
        QuestSettings settings = new QuestSettings(
                (boolean) settingsMap.getOrDefault("auto_accept", false),
                (boolean) settingsMap.getOrDefault("share_progress", false),
                (boolean) settingsMap.getOrDefault("abandon_on_death", false),
                (boolean) settingsMap.getOrDefault("abandon_on_quit", true),
                (boolean) settingsMap.getOrDefault("show_in_compass", true),
                (boolean) settingsMap.getOrDefault("show_particles", true),
                (boolean) settingsMap.getOrDefault("show_on_map", true),
                (boolean) settingsMap.getOrDefault("announce_start", true),
                (boolean) settingsMap.getOrDefault("announce_complete", true),
                (boolean) settingsMap.getOrDefault("show_in_quest_book", true)
        );

        // Display icon
        Object displayObj = config.get("display");
        String iconStr = "END_CRYSTAL";
        if (displayObj instanceof Map<?, ?> displayMap) {
            Object iconObj = displayMap.get("icon");
            if (iconObj instanceof String s) {
                iconStr = s;
            }
        }
        Material iconMat = Material.matchMaterial(iconStr);
        ItemStack icon = new ItemStack(iconMat != null ? iconMat : Material.END_CRYSTAL);
        ItemMeta meta = icon.getItemMeta();
        meta.setDisplayName(displayName);
        icon.setItemMeta(meta);

        return new QuestImpl(
                id, name, displayName, description, category, difficulty, difficultyLevel,
                cooldown, maxCompletions, partyAllowed, minPlayers, maxPlayers,
                objectives, rewards, conditions, settings, icon
        );
    }

    // Internal implementation
    private record QuestImpl(
            String id, String name, String displayName, String description,
            QuestCategory category, QuestDifficulty difficulty, int difficultyLevel,
            long cooldown, int maxCompletions, boolean partyAllowed,
            int minPlayers, int maxPlayers,
            List<Objective> objectives, RewardContainer rewards,
            List<Condition> conditions, QuestSettings settings, ItemStack displayIcon
    ) implements Quest {
        @Override public String getId() { return id; }
        @Override public String getName() { return name; }
        @Override public String getDisplayName() { return displayName; }
        @Override public String getDescription() { return description; }
        @Override public QuestCategory getCategory() { return category; }
        @Override public QuestDifficulty getDifficulty() { return difficulty; }
        @Override public int getDifficultyLevel() { return difficultyLevel; }
        @Override public long getCooldown() { return cooldown; }
        @Override public int getMaxCompletions() { return maxCompletions; }
        @Override public boolean isPartyAllowed() { return partyAllowed; }
        @Override public int getMinPlayers() { return minPlayers; }
        @Override public int getMaxPlayers() { return maxPlayers; }
        @Override public List<Objective> getObjectives() { return objectives; }
        @Override public RewardContainer getRewards() { return rewards; }
        @Override public List<Condition> getConditions() { return conditions; }
        @Override public QuestSettings getSettings() { return settings; }
        @Override public ItemStack getDisplayIcon() { return displayIcon; }

        @Override public boolean canStart(org.bukkit.entity.Player player) {
            for (Condition c : conditions) {
                if (!c.check(player)) return false;
            }
            return true;
        }
        @Override public com.horizont.quests.api.Quest.QuestProgress start(org.bukkit.entity.Player player) {
            Map<String, com.horizont.quests.api.Quest.ObjectiveProgress> objProgress = new HashMap<>();
            for (Objective obj : objectives) {
                objProgress.put(obj.getId(), new com.horizont.quests.api.Quest.ObjectiveProgress(
                        obj.getId(), 0, false, Instant.now(), null
                ));
                obj.onStart(player);
            }
            return new com.horizont.quests.api.Quest.QuestProgress(
                    id, player.getUniqueId(), objProgress, QuestStatus.IN_PROGRESS, Instant.now(), null, new HashMap<>()
            );
        }
        @Override public List<Reward> complete(org.bukkit.entity.Player player) {
            List<Reward> granted = new ArrayList<>();
            if (rewards.hasRewards()) {
                // plugin is not accessible from static record - use Bukkit to get plugin
                HorizontQuests pl = (HorizontQuests) Bukkit.getPluginManager().getPlugin("HorizontQuests");
                if (pl != null) {
                    pl.getRewardManager().grantRewards(player, rewards, new Reward.RewardContext(player, this, new HashMap<>()));
                }
            }
            return granted;
        }
        @Override public void abandon(org.bukkit.entity.Player player) {
            // Handle abandon logic
        }
    }
}