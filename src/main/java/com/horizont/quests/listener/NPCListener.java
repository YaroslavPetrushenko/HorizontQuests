package com.horizont.quests.listener;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.npc.NPCManager;
import com.horizont.quests.util.MessageUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;

import java.lang.reflect.Method;

public class NPCListener implements Listener {
    private final HorizontQuests plugin;

    public NPCListener(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        Player player = event.getPlayer();
        
        // Check if right-clicked entity is an NPC (has Citizens metadata)
        if (event.getRightClicked().hasMetadata("NPC")) {
            Object npcMeta = event.getRightClicked().getMetadata("NPC").get(0).value();
            try {
                Method getId = npcMeta.getClass().getMethod("getId");
                int npcId = (int) getId.invoke(npcMeta);
                
                NPCManager.NPCData npcData = plugin.getNPCManager().getNPCData(npcId);
                if (npcData != null) {
                    plugin.getNPCManager().showQuestDialogue(player, npcData);
                }
            } catch (Exception e) {
                // Not a Citizens NPC or error
            }
        }
    }
}