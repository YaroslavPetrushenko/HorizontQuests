package com.horizont.quests.command;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Quest;
import com.horizont.quests.config.QuestLoader;
import com.horizont.quests.core.PlayerQuestManager;
import com.horizont.quests.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.stream.Collectors;

public class QuestAdminCommand implements CommandExecutor, TabCompleter {
    private final HorizontQuests plugin;

    public QuestAdminCommand(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("horizontquests.admin.reload")) {
            sender.sendMessage(MessageUtil.get("no_permission"));
            return true;
        }

        if (args.length == 0) {
            showHelp(sender);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "create" -> createQuest(sender, args);
            case "edit" -> editQuest(sender, args);
            case "delete" -> deleteQuest(sender, args);
            case "reload" -> reloadConfigs(sender);
            case "give" -> giveQuest(sender, args);
            case "complete" -> completeQuest(sender, args);
            case "reset" -> resetQuest(sender, args);
            case "list" -> listAllQuests(sender);
            default -> {
                sender.sendMessage(MessageUtil.format("§cНеизвестная подкоманда: " + subCommand));
                showHelp(sender);
            }
        }
        return true;
    }

    private void createQuest(CommandSender sender, String[] args) {
        if (!sender.hasPermission("horizontquests.admin.create")) {
            sender.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (args.length < 3) {
            sender.sendMessage(MessageUtil.get("invalid_arguments", "/questadmin create <type> <id> [name]"));
            return;
        }

        String type = args[1];
        String id = args[2];
        String name = args.length > 3 ? String.join(" ", Arrays.copyOfRange(args, 3, args.length)) : id;

        // Create basic quest template
        Quest quest = plugin.getQuestFactory().createFromTemplate(type + "_" + id, Map.of("id", id, "name", name));
        if (quest != null) {
            plugin.getQuestManager().registerQuest(quest);
            MessageUtil.send(sender, "cmd_admin_create_success", quest.getId());
        } else {
            MessageUtil.send(sender, "cmd_admin_create_failed", "Unknown template: " + type);
        }
    }

    private void editQuest(CommandSender sender, String[] args) {
        if (!sender.hasPermission("horizontquests.admin.edit")) {
            sender.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(MessageUtil.get("invalid_arguments", "/questadmin edit <id>"));
            return;
        }

        String questId = args[1];
        Quest quest = plugin.getQuestManager().getQuest(questId);
        if (quest == null) {
            sender.sendMessage(MessageUtil.get("quest_not_found", questId));
            return;
        }

        // Open GUI editor or config editor
        if (sender instanceof Player player) {
            // TODO: Open DeluxeMenus editor
            player.sendMessage("§eРедактирование квеста " + questId + " - откройте конфиг в packages/");
        }
        MessageUtil.send(sender, "cmd_admin_edit_success", questId);
    }

    private void deleteQuest(CommandSender sender, String[] args) {
        if (!sender.hasPermission("horizontquests.admin.delete")) {
            sender.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(MessageUtil.get("invalid_arguments", "/questadmin delete <id>"));
            return;
        }

        String questId = args[1];
        plugin.getQuestManager().unregisterQuest(questId);
        MessageUtil.send(sender, "cmd_admin_delete_success", questId);
    }

    private void reloadConfigs(CommandSender sender) {
        plugin.getConfigManager().reload();
        plugin.getQuestLoader().reloadPackages();
        plugin.getIntegrationManager().init();
        MessageUtil.send(sender, "cmd_admin_reload_success");
    }

    private void giveQuest(CommandSender sender, String[] args) {
        if (!sender.hasPermission("horizontquests.admin.give")) {
            sender.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (args.length < 3) {
            sender.sendMessage(MessageUtil.get("invalid_arguments", "/questadmin give <player> <quest_id>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§cИгрок не найден: " + args[1]);
            return;
        }

        String questId = args[2];
        Quest quest = plugin.getQuestManager().getQuest(questId);
        if (quest == null) {
            sender.sendMessage(MessageUtil.get("quest_not_found", questId));
            return;
        }

        if (plugin.getPlayerQuestManager().hasActiveQuest(target.getUniqueId(), questId)) {
            sender.sendMessage("§cУ игрока уже активен этот квест!");
            return;
        }

        plugin.getPlayerQuestManager().startQuest(target.getUniqueId(), quest);
        MessageUtil.send(sender, "cmd_admin_give_success", questId, target.getName());
        MessageUtil.send(target, "cmd_quests_accept_success", quest.getDisplayName());
    }

    private void completeQuest(CommandSender sender, String[] args) {
        if (!sender.hasPermission("horizontquests.admin.complete")) {
            sender.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (args.length < 3) {
            sender.sendMessage(MessageUtil.get("invalid_arguments", "/questadmin complete <player> <quest_id>"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§cИгрок не найден: " + args[1]);
            return;
        }

        String questId = args[2];
        Quest quest = plugin.getQuestManager().getQuest(questId);
        if (quest == null) {
            sender.sendMessage(MessageUtil.get("quest_not_found", questId));
            return;
        }

        if (!plugin.getPlayerQuestManager().hasActiveQuest(target.getUniqueId(), questId)) {
            sender.sendMessage("§cУ игрока нет активного квеста " + questId);
            return;
        }

        plugin.getPlayerQuestManager().completeQuest(target.getUniqueId(), questId);
        MessageUtil.send(sender, "cmd_admin_complete_success", questId, target.getName());
    }

    private void resetQuest(CommandSender sender, String[] args) {
        if (!sender.hasPermission("horizontquests.admin.reset")) {
            sender.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(MessageUtil.get("invalid_arguments", "/questadmin reset <player> [quest_id]"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage("§cИгрок не найден: " + args[1]);
            return;
        }

        if (args.length > 2) {
            String questId = args[2];
            plugin.getPlayerQuestManager().abandonQuest(target.getUniqueId(), questId);
            plugin.getCooldownManager().removeCooldown(target.getUniqueId(), questId);
            MessageUtil.send(sender, "cmd_admin_reset_success", questId, target.getName());
        } else {
            // Reset all
            plugin.getPlayerQuestManager().getAllProgress(target.getUniqueId()).forEach((id, p) -> {
                plugin.getPlayerQuestManager().abandonQuest(target.getUniqueId(), id);
                plugin.getCooldownManager().removeCooldown(target.getUniqueId(), id);
            });
            MessageUtil.send(sender, "cmd_admin_reset_success", "ALL", target.getName());
        }
    }

    private void listAllQuests(CommandSender sender) {
        if (!sender.hasPermission("horizontquests.admin.list")) {
            sender.sendMessage(MessageUtil.get("no_permission"));
            return;
        }

        Collection<Quest> quests = plugin.getQuestManager().getAllQuests();
        sender.sendMessage(MessageUtil.get("cmd_admin_list_header", quests.size()));

        for (Quest quest : quests) {
            sender.sendMessage(MessageUtil.get("cmd_admin_list_entry", 
                    quest.getId(), quest.getDisplayName(), quest.getCategory().getDisplayName()));
        }
    }

    private void showHelp(CommandSender sender) {
        sender.sendMessage("§b§l=== Админ команды HorizontQuests ===");
        sender.sendMessage("§e/questadmin create <type> <id> [name] §7- Создать квест");
        sender.sendMessage("§e/questadmin edit <id> §7- Редактировать квест");
        sender.sendMessage("§e/questadmin delete <id> §7- Удалить квест");
        sender.sendMessage("§e/questadmin reload §7- Перезагрузить конфиги");
        sender.sendMessage("§e/questadmin give <player> <quest_id> §7- Выдать квест игроку");
        sender.sendMessage("§e/questadmin complete <player> <quest_id> §7- Принудительно завершить");
        sender.sendMessage("§e/questadmin reset <player> [quest_id] §7- Сбросить прогресс");
        sender.sendMessage("§e/questadmin list §7- Список всех квестов");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            completions.addAll(Arrays.asList("create", "edit", "delete", "reload", "give", "complete", "reset", "list"));
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (sub.equals("create")) {
                completions.addAll(Arrays.asList("daily", "weekly", "combat", "economy", "event", "main"));
            } else if (sub.equals("edit") || sub.equals("delete") || sub.equals("give") || sub.equals("complete") || sub.equals("reset")) {
                completions.addAll(plugin.getQuestManager().getAllQuests().stream()
                        .map(Quest::getId)
                        .collect(Collectors.toList()));
            } else if (sub.equals("give") || sub.equals("complete") || sub.equals("reset")) {
                completions.addAll(Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .collect(Collectors.toList()));
            }
        } else if (args.length == 3) {
            String sub = args[0].toLowerCase();
            if (sub.equals("give") || sub.equals("complete") || sub.equals("reset")) {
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