package com.horizont.quests.listener;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Quest;
import com.horizont.quests.api.Objective;
import com.horizont.quests.api.Objective.ObjectiveType;
import com.horizont.quests.core.PlayerQuestManager;
import com.horizont.quests.manager.ObjectiveManager;
import com.horizont.quests.util.MessageUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;

public class QuestProgressListener implements Listener {
    private final HorizontQuests plugin;

    public QuestProgressListener(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        if (!(event.getEntity().getKiller() instanceof Player player)) return;
        UUID playerId = player.getUniqueId();

        String entityType = event.getEntityType().name().toLowerCase();
        String entityKey = "minecraft:" + entityType;

        processObjectiveProgress(playerId, ObjectiveType.KILL, entityKey, 1);
        processObjectiveProgress(playerId, ObjectiveType.KILL, entityType, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        UUID playerId = player.getUniqueId();

        ItemStack result = event.getRecipe().getResult();
        String itemKey = getItemKey(result);

        processObjectiveProgress(playerId, ObjectiveType.CRAFT, itemKey, result.getAmount());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        String entityKey = "minecraft:" + event.getRightClicked().getType().name().toLowerCase();

        processObjectiveProgress(playerId, ObjectiveType.INTERACT, entityKey, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInteractBlock(PlayerInteractEvent event) {
        if (!event.hasBlock()) return;
        UUID playerId = event.getPlayer().getUniqueId();
        String blockKey = "minecraft:" + event.getClickedBlock().getType().name().toLowerCase();

        if (event.getAction().name().contains("RIGHT_CLICK")) {
            processObjectiveProgress(playerId, ObjectiveType.INTERACT, blockKey, 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        String blockKey = "minecraft:" + event.getBlock().getType().name().toLowerCase();

        processObjectiveProgress(playerId, ObjectiveType.BREAK, blockKey, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();
        String blockKey = "minecraft:" + event.getBlock().getType().name().toLowerCase();

        processObjectiveProgress(playerId, ObjectiveType.PLACE, blockKey, 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        UUID playerId = player.getUniqueId();

        // Check for collect/deliver objectives
        ItemStack cursor = event.getCursor();
        if (cursor != null && cursor.getAmount() > 0) {
            String itemKey = getItemKey(cursor);
            processObjectiveProgress(playerId, ObjectiveType.COLLECT, itemKey, cursor.getAmount());
        }
    }

    private void processObjectiveProgress(UUID playerId, ObjectiveType type, String target, int amount) {
        // Get all active quests for this player
        PlayerQuestManager pqm = plugin.getPlayerQuestManager();
        var activeQuests = pqm.getActiveQuests(playerId);

        for (var progress : activeQuests) {
            Quest quest = plugin.getQuestManager().getQuest(progress.questId());
            if (quest == null) continue;

            for (Objective objective : quest.getObjectives()) {
                if (objective.getType() != type) continue;

                // Check if objective target matches
                Object objTarget = objective.getTarget();
                boolean matches = false;
                if (objTarget instanceof String str) {
                    matches = str.equalsIgnoreCase(target) || 
                            str.equalsIgnoreCase(target.replace("minecraft:", ""));
                } else if (objTarget instanceof Map<?, ?> map) {
                    Object itemObj = map.get("item");
                    Object entityObj = map.get("entity");
                    Object blockObj = map.get("block");
                    matches = (itemObj instanceof String && itemObj.equals(target)) ||
                            (entityObj instanceof String && entityObj.equals(target)) ||
                            (blockObj instanceof String && blockObj.equals(target));
                }

                if (matches && !progress.objectives().getOrDefault(objective.getId(), 
                        new com.horizont.quests.api.Quest.ObjectiveProgress("", 0, false, null, null)).completed()) {
                    
                    // Check conditions
                    if (!plugin.getConditionManager().checkAll(Bukkit.getPlayer(playerId), objective.getConditions())) {
                        continue;
                    }

                    // Update progress
                    pqm.updateObjectiveProgress(playerId, progress.questId(), objective.getId(), amount);

                    // Send progress notification
                    Player p = Bukkit.getPlayer(playerId);
                    if (p != null && objective.isNotifyProgress()) {
                        var objProg = progress.objectives().get(objective.getId());
                        if (objProg != null) {
                            int current = Math.min(objProg.currentAmount() + amount, objective.getRequiredAmount());
                            String msg = objective.getNotifyProgress()
                                    .replace("%current%", String.valueOf(current))
                                    .replace("%required%", String.valueOf(objective.getRequiredAmount()));
                            MessageUtil.send(p, msg);
                        }
                    }

                    // Check completion
                    if (pqm.getProgress(playerId, progress.questId()) != null) {
                        var newProg = pqm.getProgress(playerId, progress.questId());
                        var objProg = newProg.objectives().get(objective.getId());
                        if (objProg != null && objProg.completed() && objective.isNotifyComplete()) {
                            Player p2 = Bukkit.getPlayer(playerId);
                            if (p2 != null) {
                                MessageUtil.send(p2, objective.getNotifyComplete());
                            }
                        }
                    }
                }
            }
        }
    }

    private String getItemKey(ItemStack item) {
        if (item == null) return "";
        return "minecraft:" + item.getType().name().toLowerCase();
    }
}