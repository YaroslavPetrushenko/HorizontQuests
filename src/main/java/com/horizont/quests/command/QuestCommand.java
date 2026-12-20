package com.horizont.quests.command;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Quest;
import com.horizont.quests.api.Quest.QuestCategory;
import com.horizont.quests.core.PlayerQuestManager;
import com.horizont.quests.util.MessageUtil;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class QuestCommand implements CommandExecutor, TabCompleter {
    private final HorizontQuests plugin;

    public QuestCommand(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MessageUtil.format(MessageUtil.get("player_only")));
            return true;
        }

        if (args.length == 0) {
            showHelp(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "menu", "m" -> openMenu(player);
            case "list", "l" -> listQuests(player, args.length > 1 ? args[1] : null);
            case "accept", "a" -> acceptQuest(player, args.length > 1 ? args[1] : null);
            case "abandon", "ab" -> abandonQuest(player, args.length > 1 ? args[1] : null);
            case "progress", "p" -> showProgress(player, args.length > 1 ? args[1] : null);
            case "journal", "j" -> showJournal(player);
            case "rewards", "r" -> showRewards(player, args.length > 1 ? args[1] : null);
            case "help", "h" -> showHelp(player);
            default -> {
                player.sendMessage(MessageUtil.format("§cНеизвестная подкоманда: " + subCommand));
                showHelp(player);
            }
        }
        return true;
    }

    private void openMenu(Player player) {
        if (!player.hasPermission("horizontquests.menu")) {
            player.sendMessage(MessageUtil.get("no_permission"));
            return;
        }
        // Open DeluxeMenus GUI
        plugin.getServer().dispatchCommand(player, "menu quests");
        MessageUtil.send(player, "cmd_quests_menu_open");
    }

    private void listQuests(Player player, String categoryStr) {
        if (!player.hasPermission("horizontquests.list")) {
            player.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        QuestCategory category = null;
        if (categoryStr != null) {
            try {
                category = QuestCategory.fromId(categoryStr);
            } catch (Exception ignored) {}
        }

        List<Quest> quests = category != null 
                ? plugin.getQuestManager().getQuestsByCategory(category)
                : plugin.getQuestManager().getAvailableQuests(player);

        player.sendMessage(MessageUtil.get("cmd_quests_list_header", 
                category != null ? category.getDisplayName() : "Все"));

        if (quests.isEmpty()) {
            player.sendMessage(MessageUtil.get("cmd_quests_list_empty"));
            return;
        }

        for (Quest quest : quests) {
            String status = plugin.getPlayerQuestManager().hasCompletedQuest(player.getUniqueId(), quest.getId()) ? "§a✓" :
                    plugin.getPlayerQuestManager().hasActiveQuest(player.getUniqueId(), quest.getId()) ? "§e▶" : "§7○";
            player.sendMessage(MessageUtil.get("cmd_quests_list_entry", 
                    status, quest.getDisplayName(), quest.getCategory().getDisplayName()));
        }
    }

    private void acceptQuest(Player player, String questId) {
        if (!player.hasPermission("horizontquests.accept")) {
            player.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (questId == null) {
            player.sendMessage(MessageUtil.get("invalid_arguments", "/quests accept <id>"));
            return;
        }

        Quest quest = plugin.getQuestManager().getQuest(questId);
        if (quest == null) {
            player.sendMessage(MessageUtil.get("quest_not_found", questId));
            return;
        }

        if (plugin.getPlayerQuestManager().hasActiveQuest(player.getUniqueId(), questId)) {
            player.sendMessage(MessageUtil.get("quest_already_active"));
            return;
        }

        if (plugin.getPlayerQuestManager().hasCompletedQuest(player.getUniqueId(), questId)) {
            if (quest.getMaxCompletions() > 0) {
                player.sendMessage(MessageUtil.get("quest_already_completed"));
                return;
            }
            // Check cooldown
            if (plugin.getCooldownManager().isOnCooldown(player.getUniqueId(), questId)) {
                long remaining = plugin.getCooldownManager().getRemainingCooldown(player.getUniqueId(), questId);
                player.sendMessage(MessageUtil.get("quest_on_cooldown", remaining));
                return;
            }
        }

        if (!quest.canStart(player)) {
            player.sendMessage(MessageUtil.get("quest_requirements_not_met"));
            return;
        }

        if (plugin.getPlayerQuestManager().getActiveCount(player.getUniqueId()) >= 
                plugin.getConfigManager().getInt("quests.max_active_quests_per_player", 5)) {
            player.sendMessage(MessageUtil.get("quest_max_active", 
                    plugin.getConfigManager().getInt("quests.max_active_quests_per_player", 5)));
            return;
        }

        plugin.getPlayerQuestManager().startQuest(player.getUniqueId(), quest);
        MessageUtil.send(player, "cmd_quests_accept_success", quest.getDisplayName());
    }

    private void abandonQuest(Player player, String questId) {
        if (!player.hasPermission("horizontquests.abandon")) {
            player.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (questId == null) {
            player.sendMessage(MessageUtil.get("invalid_arguments", "/quests abandon <id>"));
            return;
        }

        if (!plugin.getPlayerQuestManager().hasActiveQuest(player.getUniqueId(), questId)) {
            player.sendMessage(MessageUtil.get("quest_not_active", questId));
            return;
        }

        Quest quest = plugin.getQuestManager().getQuest(questId);
        if (quest != null) {
            quest.abandon(player);
        }
        plugin.getPlayerQuestManager().abandonQuest(player.getUniqueId(), questId);
        MessageUtil.send(player, "cmd_quests_abandon_success", questId);
    }

    private void showProgress(Player player, String questId) {
        if (!player.hasPermission("horizontquests.progress")) {
            player.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (questId != null) {
            Quest quest = plugin.getQuestManager().getQuest(questId);
            if (quest == null) {
                player.sendMessage(MessageUtil.get("quest_not_found", questId));
                return;
            }

            var progress = plugin.getPlayerQuestManager().getProgress(player.getUniqueId(), questId);
            if (progress == null) {
                player.sendMessage(MessageUtil.get("quest_not_active", questId));
                return;
            }

            player.sendMessage(MessageUtil.get("cmd_quests_progress_header", quest.getDisplayName()));
            for (var obj : quest.getObjectives()) {
                var objProg = progress.objectives().get(obj.getId());
                if (objProg != null) {
                    String status = objProg.completed() ? "§a✓" : "§e▶";
                    player.sendMessage(MessageUtil.get("cmd_quests_progress_entry",
                            status + " " + obj.getName(), objProg.currentAmount(), obj.getRequiredAmount(), ""));
                }
            }
        } else {
            // Show all active quests
            List<com.horizont.quests.api.Quest.QuestProgress> active = plugin.getPlayerQuestManager().getActiveQuests(player.getUniqueId());
            if (active.isEmpty()) {
                player.sendMessage("§7Нет активных квестов.");
                return;
            }
            for (com.horizont.quests.api.Quest.QuestProgress p : active) {
                Quest q = plugin.getQuestManager().getQuest(p.questId());
                if (q != null) {
                    player.sendMessage("§e" + q.getDisplayName() + " §7(" + p.objectives().size() + " целей)");
                }
            }
        }
    }

    private void showJournal(Player player) {
        if (!player.hasPermission("horizontquests.journal")) {
            player.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        List<com.horizont.quests.api.Quest.QuestProgress> completed = plugin.getPlayerQuestManager().getCompletedQuests(player.getUniqueId());
        player.sendMessage(MessageUtil.get("cmd_quests_journal_header"));

        if (completed.isEmpty()) {
            player.sendMessage(MessageUtil.get("cmd_quests_journal_empty"));
            return;
        }

        for (com.horizont.quests.api.Quest.QuestProgress p : completed) {
            Quest q = plugin.getQuestManager().getQuest(p.questId());
            if (q != null) {
                player.sendMessage(MessageUtil.get("cmd_quests_journal_completed", q.getDisplayName(), p.completedAt().toString()));
            }
        }
    }

    private void showRewards(Player player, String questId) {
        if (!player.hasPermission("horizontquests.rewards")) {
            player.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (questId == null) {
            player.sendMessage(MessageUtil.get("invalid_arguments", "/quests rewards <id>"));
            return;
        }

        Quest quest = plugin.getQuestManager().getQuest(questId);
        if (quest == null) {
            player.sendMessage(MessageUtil.get("quest_not_found", questId));
            return;
        }

        player.sendMessage(MessageUtil.get("cmd_quests_rewards_header", quest.getDisplayName()));

        var rewards = quest.getRewards();
        if (rewards.getMoney() > 0) {
            player.sendMessage(MessageUtil.get("cmd_quests_rewards_money", rewards.getMoney()));
        }
        if (rewards.getExperience() > 0) {
            player.sendMessage(MessageUtil.get("cmd_quests_rewards_exp", rewards.getExperience()));
        }
        for (var item : rewards.getItems()) {
            player.sendMessage(MessageUtil.get("cmd_quests_rewards_item", item.itemId(), item.amount()));
        }
        for (var item : rewards.getItemsCustom()) {
            player.sendMessage(MessageUtil.get("cmd_quests_rewards_item", item.itemId() + " (custom)", item.amount()));
        }
        for (String cmd : rewards.getCommands()) {
            player.sendMessage(MessageUtil.get("cmd_quests_rewards_command", cmd));
        }
        for (String perm : rewards.getPermissions()) {
            player.sendMessage(MessageUtil.get("cmd_quests_rewards_permission", perm));
        }
        if (rewards.getReputation() != null) {
            player.sendMessage(MessageUtil.get("cmd_quests_rewards_reputation", 
                    rewards.getReputation().faction(), rewards.getReputation().amount()));
        }
        if (rewards.getTowny() != null) {
            player.sendMessage(MessageUtil.get("cmd_quests_rewards_towny",
                    rewards.getTowny().claimBlocks(),
                    rewards.getTowny().nationReputation() != null ? rewards.getTowny().nationReputation().nation() : "none",
                    rewards.getTowny().nationReputation() != null ? rewards.getTowny().nationReputation().amount() : 0));
        }
    }

    private void showHelp(Player player) {
        player.sendMessage(MessageUtil.get("cmd_quests_help_header"));
        player.sendMessage(MessageUtil.get("cmd_quests_help_menu"));
        player.sendMessage(MessageUtil.get("cmd_quests_help_list"));
        player.sendMessage(MessageUtil.get("cmd_quests_help_accept"));
        player.sendMessage(MessageUtil.get("cmd_quests_help_abandon"));
        player.sendMessage(MessageUtil.get("cmd_quests_help_progress"));
        player.sendMessage(MessageUtil.get("cmd_quests_help_journal"));
        player.sendMessage(MessageUtil.get("cmd_quests_help_rewards"));
        player.sendMessage(MessageUtil.get("cmd_quests_help_help"));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!(sender instanceof Player)) return Collections.emptyList();

        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("menu", "list", "accept", "abandon", "progress", "journal", "rewards", "help"));
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("list")) {
                completions.addAll(Arrays.asList("main", "daily", "weekly", "event", "combat", "economy", "nation", "town"));
            } else if (sub.equals("accept") || sub.equals("abandon") || sub.equals("progress") || sub.equals("rewards")) {
                completions.addAll(plugin.getQuestManager().getAllQuests().stream()
                        .map(Quest::getId)
                        .collect(Collectors.toList()));
            }
        }

        return completions.stream()
                .filter(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase()))
                .collect(Collectors.toList());
    }
}