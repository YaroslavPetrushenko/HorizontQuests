package com.horizont.quests.util;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.config.ConfigManager;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MessageUtil {
    private static HorizontQuests plugin;
    private static ConfigManager configManager;
    private static final Pattern HEX_PATTERN = Pattern.compile("&#([A-Fa-f0-9]{6})");
    private static final Pattern GRADIENT_PATTERN = Pattern.compile("<gradient:#([A-Fa-f0-9]{6}):#([A-Fa-f0-9]{6})>(.*?)</gradient>");

    public static void init(HorizontQuests plugin) {
        MessageUtil.plugin = plugin;
        MessageUtil.configManager = plugin.getConfigManager();
    }

    public static void send(CommandSender sender, String messageKey) {
        send(sender, messageKey, new Object[0]);
    }

    public static void send(CommandSender sender, String messageKey, Object... args) {
        if (sender == null) return;
        String message = configManager.getMessage(messageKey);
        message = format(message, args);
        sender.sendMessage(message);
    }

    public static void send(Player player, String messageKey) {
        send((CommandSender) player, messageKey);
    }

    public static void send(Player player, String messageKey, Object... args) {
        send((CommandSender) player, messageKey, args);
    }

    public static void sendActionBar(Player player, String messageKey, Object... args) {
        if (player == null) return;
        String message = configManager.getMessage(messageKey);
        message = format(message, args);
        player.sendActionBar(net.kyori.adventure.text.Component.text(message));
    }

    public static void sendTitle(Player player, String titleKey, String subtitleKey, Object... args) {
        if (player == null) return;
        String title = format(configManager.getMessage(titleKey), args);
        String subtitle = format(configManager.getMessage(subtitleKey), args);
        player.sendTitle(title, subtitle, 10, 70, 20);
    }

    public static void broadcast(String messageKey, Object... args) {
        String message = format(configManager.getMessage(messageKey), args);
        plugin.getServer().broadcastMessage(message);
    }

    public static void broadcast(String message) {
        plugin.getServer().broadcastMessage(format(message));
    }

    public static String get(String messageKey) {
        return format(configManager.getMessage(messageKey));
    }

    public static String get(String messageKey, Object... args) {
        return format(configManager.getMessage(messageKey), args);
    }

    public static List<String> getList(String messageKey) {
        return configManager.getMessageList(messageKey).stream()
                .map(MessageUtil::format)
                .toList();
    }

    public static String format(String message) {
        if (message == null) return "";
        return format(message, new Object[0]);
    }

    public static String format(String message, Object... args) {
        if (message == null) return "";
        
        // Replace placeholders
        for (int i = 0; i < args.length; i++) {
            message = message.replace("{" + i + "}", args[i] != null ? args[i].toString() : "null");
        }
        
        // Replace %player% and other common placeholders
        message = message.replace("%prefix%", configManager.getMessage("prefix", "§b§lHorizontQuests §8» "));
        
        // Color codes
        message = ChatColor.translateAlternateColorCodes('&', message);
        
        // Hex colors &#RRGGBB
        Matcher hexMatcher = HEX_PATTERN.matcher(message);
        StringBuffer sb = new StringBuffer();
        while (hexMatcher.find()) {
            String hex = hexMatcher.group(1);
            int color = Integer.parseInt(hex, 16);
            hexMatcher.appendReplacement(sb, net.kyori.adventure.text.format.TextColor.color(color).toString());
        }
        hexMatcher.appendTail(sb);
        message = sb.toString();
        
        // Legacy color codes §
        message = message.replace("§", "§");
        
        return message;
    }

    public static String formatLegacy(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }

    public static void sendPrefixed(Player player, String message) {
        send(player, "prefix");
        player.sendMessage(format(message));
    }
}