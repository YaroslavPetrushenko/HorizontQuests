package com.horizont.quests.core;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Quest;
import com.horizont.quests.api.Quest.QuestCategory;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class QuestFactory {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.QuestFactory");
    private final Map<String, QuestTemplate> templates = new ConcurrentHashMap<>();

    public QuestFactory(HorizontQuests plugin) {
        this.plugin = plugin;
        registerDefaultTemplates();
    }

    private void registerDefaultTemplates() {
        // Daily quest templates
        templates.put("daily_kill", new QuestTemplate(
                "daily_kill_%s", QuestCategory.DAILY, "§e§lЕжедневная охота: %s",
                "§7Убейте %amount% %entity%", "DIAMOND_SWORD",
                Map.of("type", "KILL", "target", "%entity%", "amount", "%amount%"),
                Map.of("money", 100, "experience", 50)
        ));

        templates.put("daily_collect", new QuestTemplate(
                "daily_collect_%s", QuestCategory.DAILY, "§e§lСбор ресурсов: %s",
                "§7Соберите %amount% %item%", "CHEST",
                Map.of("type", "COLLECT", "target", "%item%", "amount", "%amount%"),
                Map.of("money", 150, "experience", 75)
        ));

        // Weekly quest templates
        templates.put("weekly_build", new QuestTemplate(
                "weekly_build_%s", QuestCategory.WEEKLY, "§d§lСтроительство недели: %s",
                "§7Постройте %amount% %block%", "BRICKS",
                Map.of("type", "PLACE", "target", "%block%", "amount", "%amount%"),
                Map.of("money", 500, "experience", 200)
        ));

        // Combat templates
        templates.put("combat_kill", new QuestTemplate(
                "combat_kill_%s", QuestCategory.COMBAT, "§c§lБойцовский вызов: %s",
                "§7Победите %amount% %entity%", "DIAMOND_SWORD",
                Map.of("type", "KILL", "target", "%entity%", "amount", "%amount%"),
                Map.of("money", 300, "experience", 150)
        ));

        // Economy templates
        templates.put("economy_deliver", new QuestTemplate(
                "economy_deliver_%s", QuestCategory.ECONOMY, "§e§lДоставка: %s",
                "§7Доставить %amount% %item% к %npc%", "GOLD_INGOT",
                Map.of("type", "DELIVER", "target", "%item%", "amount", "%amount%", "npc", "%npc%"),
                Map.of("money", 400, "experience", 100)
        ));
    }

    public Quest createFromTemplate(String templateId, Map<String, String> params) {
        QuestTemplate template = templates.get(templateId);
        if (template == null) return null;

        String questId = String.format(template.idPattern(), params.getOrDefault("id", UUID.randomUUID().toString().substring(0, 8)));
        String name = String.format(template.namePattern(), params.getOrDefault("name", ""));
        String description = String.format(template.descPattern(), params);
        
        // Build objectives and rewards from template with params
        return plugin.getQuestManager().buildQuestFromConfig(questId, buildConfig(questId, name, description, template, params));
    }

    public Quest createDailyQuest(String id, String entity, int amount) {
        return createFromTemplate("daily_kill", Map.of("id", id, "entity", entity, "amount", String.valueOf(amount)));
    }

    public Quest createWeeklyQuest(String id, String block, int amount) {
        return createFromTemplate("weekly_build", Map.of("id", id, "block", block, "amount", String.valueOf(amount)));
    }

    public Quest createCombatQuest(String id, String entity, int amount) {
        return createFromTemplate("combat_kill", Map.of("id", id, "entity", entity, "amount", String.valueOf(amount)));
    }

    public Quest createEconomyQuest(String id, String item, int amount, String npc) {
        return createFromTemplate("economy_deliver", Map.of("id", id, "item", item, "amount", String.valueOf(amount), "npc", npc));
    }

    private Map<String, Object> buildConfig(String questId, String name, String description, QuestTemplate template, Map<String, String> params) {
        Map<String, Object> config = new HashMap<>();
        config.put("id", questId);
        config.put("name", name);
        config.put("display_name", name);
        config.put("description", description);
        config.put("category", template.category().getId());
        config.put("difficulty", "NORMAL");
        config.put("difficulty_level", 2);
        config.put("cooldown", template.category() == QuestCategory.DAILY ? 86400 : template.category() == QuestCategory.WEEKLY ? 604800 : 0);
        config.put("max_completions", 1);
        config.put("party_allowed", false);
        config.put("min_players", 1);
        config.put("max_players", 1);

        // Objectives
        Map<String, Object> objectives = new HashMap<>();
        Map<String, Object> obj = new HashMap<>(template.objectiveTemplate());
        // Replace placeholders
        for (Map.Entry<String, Object> e : obj.entrySet()) {
            if (e.getValue() instanceof String str) {
                for (Map.Entry<String, String> p : params.entrySet()) {
                    str = str.replace("%" + p.getKey() + "%", p.getValue());
                }
                obj.put(e.getKey(), str);
            }
        }
        objectives.put("obj_1", obj);
        config.put("objectives", objectives);

        // Rewards
        config.put("rewards", template.rewardTemplate());

        // Settings
        config.put("settings", Map.of(
                "auto_accept", false,
                "share_progress", false,
                "abandon_on_death", false,
                "abandon_on_quit", true,
                "show_in_compass", true,
                "show_particles", true,
                "show_on_map", true,
                "announce_start", true,
                "announce_complete", true,
                "show_in_quest_book", true
        ));

        // Display
        config.put("display", Map.of(
                "icon", template.iconMaterial(),
                "name", name
        ));

        return config;
    }

    public void registerTemplate(String id, QuestTemplate template) {
        templates.put(id, template);
    }

    public QuestTemplate getTemplate(String id) {
        return templates.get(id);
    }

    public record QuestTemplate(
            String idPattern,
            QuestCategory category,
            String namePattern,
            String descPattern,
            String iconMaterial,
            Map<String, Object> objectiveTemplate,
            Map<String, Object> rewardTemplate
    ) {}
}