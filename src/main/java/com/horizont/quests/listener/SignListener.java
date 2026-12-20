package com.horizont.quests.listener;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.core.QuestBoardManager;
import com.horizont.quests.util.MessageUtil;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.entity.Player;

public class SignListener implements Listener {
    private final HorizontQuests plugin;

    public SignListener(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onSignChange(SignChangeEvent event) {
        Player player = event.getPlayer();
        Sign sign = (Sign) event.getBlock().getState();

        if (event.getLine(0).equalsIgnoreCase("[QuestBoard]")) {
            if (!player.hasPermission("horizontquests.admin.create")) {
                player.sendMessage(MessageUtil.get("no_permission"));
                event.setCancelled(true);
                return;
            }

            String boardName = event.getLine(1);
            if (boardName.isEmpty()) {
                player.sendMessage("§cУкажите название доски на 2-й строке!");
                event.setCancelled(true);
                return;
            }

            String categoryStr = event.getLine(2).isEmpty() ? "main" : event.getLine(2).toLowerCase();
            
            plugin.getBoardManager().createBoard(boardName, sign.getLocation(), 
                    com.horizont.quests.api.Quest.QuestCategory.fromId(categoryStr));
            
            // Update sign
            event.setLine(0, "§b§l[QuestBoard]");
            event.setLine(1, "§e" + boardName);
            event.setLine(2, "§7Категория: " + categoryStr);
            event.setLine(3, "§aГотово!");

            player.sendMessage(MessageUtil.get("board_created", boardName));
        }
    }
}