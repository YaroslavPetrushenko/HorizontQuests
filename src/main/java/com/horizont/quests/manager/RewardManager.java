package com.horizont.quests.manager;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Reward;
import com.horizont.quests.reward.RewardContainer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class RewardManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.RewardManager");

    public RewardManager(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    public RewardContainer buildRewards(Map<String, Object> config) {
        if (config == null) return RewardContainer.empty();

        RewardContainer container = RewardContainer.empty();

        // Money
        if (config.containsKey("money")) {
            container.money(((Number) config.get("money")).doubleValue());
        }

        // Experience
        if (config.containsKey("experience")) {
            container.experience(((Number) config.get("experience")).intValue());
        }

        // Items (simple)
        List<?> items = (List<?>) config.get("items");
        if (items != null) {
            for (Object item : items) {
                if (item instanceof String str) {
                    String[] parts = str.split(" ");
                    if (parts.length >= 2) {
                        container.addItem(new RewardContainer.RewardItem(parts[0], Integer.parseInt(parts[1])));
                    }
                } else if (item instanceof Map<?, ?> map) {
                    String itemId = (String) map.get("item");
                    Object amountObj = map.get("amount");
                    int amount = amountObj instanceof Number ? ((Number) amountObj).intValue() : 1;
                    container.addItem(new RewardContainer.RewardItem(itemId, amount));
                }
            }
        }

        // Custom items with NBT
        List<?> itemsCustom = (List<?>) config.get("items_custom");
        if (itemsCustom != null) {
            for (Object item : itemsCustom) {
                if (item instanceof Map<?, ?> map) {
                    String itemId = (String) map.get("item");
                    Object amountObj = map.get("amount");
                    int amount = amountObj instanceof Number ? ((Number) amountObj).intValue() : 1;
                    String nbt = (String) map.get("nbt");
                    container.addCustomItem(new RewardContainer.RewardItemCustom(itemId, amount, nbt));
                }
            }
        }

        // Commands
        List<?> commands = (List<?>) config.get("commands");
        if (commands != null) {
            for (Object cmd : commands) {
                if (cmd instanceof String str) {
                    container.addCommand(str);
                }
            }
        }

        // Permissions
        List<?> permissions = (List<?>) config.get("permissions");
        if (permissions != null) {
            for (Object perm : permissions) {
                if (perm instanceof String str) {
                    container.addPermission(str);
                }
            }
        }

        // Reputation
        Map<?, ?> rep = (Map<?, ?>) config.get("reputation");
        if (rep != null) {
            String faction = (String) rep.get("faction");
            Object amountObj = rep.get("amount");
            int amount = amountObj instanceof Number ? ((Number) amountObj).intValue() : 0;
            container.reputation(new RewardContainer.RewardReputation(faction, amount));
        }

        // Towny
        Map<?, ?> towny = (Map<?, ?>) config.get("towny");
        if (towny != null) {
            Object claimObj = towny.get("claim_blocks");
            int claimBlocks = claimObj instanceof Number ? ((Number) claimObj).intValue() : 0;
            Object bankObj = towny.get("town_bank");
            double townBank = bankObj instanceof Number ? ((Number) bankObj).doubleValue() : 0.0;
            
            RewardContainer.RewardTowny.NationRep nationRep = null;
            Map<?, ?> nr = (Map<?, ?>) towny.get("nation_reputation");
            if (nr != null) {
                String nation = (String) nr.get("nation");
                Object amountObj = nr.get("amount");
                int amount = amountObj instanceof Number ? ((Number) amountObj).intValue() : 0;
                nationRep = new RewardContainer.RewardTowny.NationRep(nation, amount);
            }
            container.towny(new RewardContainer.RewardTowny(claimBlocks, nationRep, townBank));
        }

        // Custom commands
        List<?> customCmds = (List<?>) config.get("custom_commands");
        if (customCmds != null) {
            for (Object cmd : customCmds) {
                if (cmd instanceof Map<?, ?> map) {
                    String command = (String) map.get("command");
                    Object consoleObj = map.get("console");
                    boolean console = consoleObj instanceof Boolean ? (Boolean) consoleObj : true;
                    container.addCustomCommand(new RewardContainer.RewardCustomCommand(command, console));
                } else if (cmd instanceof String str) {
                    container.addCustomCommand(new RewardContainer.RewardCustomCommand(str, true));
                }
            }
        }

        return container;
    }

    public void grantRewards(Player player, RewardContainer container, Reward.RewardContext context) {
        if (!container.hasRewards()) return;

        // Money - use reflection for Vault
        if (container.getMoney() > 0) {
            grantMoney(player, container.getMoney());
        }

        // Experience
        if (container.getExperience() > 0) {
            player.giveExp(container.getExperience());
        }

        // Items
        for (RewardContainer.RewardItem item : container.getItems()) {
            giveItem(player, item.itemId(), item.amount());
        }

        // Custom items
        for (RewardContainer.RewardItemCustom item : container.getItemsCustom()) {
            giveCustomItem(player, item.itemId(), item.amount(), item.nbt());
        }

        // Commands (as player)
        for (String cmd : container.getCommands()) {
            executeCommand(player, cmd, false);
        }

        // Custom commands
        for (RewardContainer.RewardCustomCommand cmd : container.getCustomCommands()) {
            executeCommand(player, cmd.command(), cmd.console());
        }

        // Permissions - use reflection for LuckPerms
        for (String perm : container.getPermissions()) {
            grantPermission(player, perm);
        }

        // Reputation
        if (container.getReputation() != null) {
            grantReputation(player, container.getReputation());
        }

        // Towny - use reflection
        if (container.getTowny() != null) {
            grantTownyRewards(player, container.getTowny());
        }
    }

    private void grantMoney(Player player, double amount) {
        try {
            Class<?> vaultClass = Class.forName("net.milkbowl.vault.economy.Economy");
            Object economy = plugin.getServer().getServicesManager().getRegistration(vaultClass).getProvider();
            Method deposit = vaultClass.getMethod("depositPlayer", Player.class, double.class);
            deposit.invoke(economy, player, amount);
            com.horizont.quests.util.MessageUtil.send(player, "reward_money", String.valueOf(amount));
        } catch (Exception e) {
            log.warning("Vault не доступен для выдачи денег: " + e.getMessage());
        }
    }

    private void giveItem(Player player, String itemId, int amount) {
        try {
            String[] parts = itemId.split(":");
            String namespace = parts.length > 1 ? parts[0] : "minecraft";
            String materialName = parts.length > 1 ? parts[1] : parts[0];
            
            org.bukkit.Material material = org.bukkit.Material.matchMaterial(materialName.toUpperCase());
            if (material != null) {
                ItemStack stack = new ItemStack(material, amount);
                player.getInventory().addItem(stack);
            } else {
                log.warning("Неизвестный материал: " + itemId);
            }
        } catch (Exception e) {
            log.warning("Ошибка выдачи предмета " + itemId + ": " + e.getMessage());
        }
    }

    private void giveCustomItem(Player player, String itemId, int amount, String nbt) {
        giveItem(player, itemId, amount);
        // TODO: Apply NBT via NMS or ItemStack manipulation
    }

    private void executeCommand(Player player, String command, boolean console) {
        String processed = command.replace("%player%", player.getName());
        if (console) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), processed);
        } else {
            Bukkit.dispatchCommand(player, processed);
        }
    }

    private void grantPermission(Player player, String permission) {
        try {
            Class<?> luckPermsClass = Class.forName("me.lucko.luckperms.LuckPermsProvider");
            Object luckPerms = luckPermsClass.getMethod("get").invoke(null);
            Object userManager = luckPerms.getClass().getMethod("getUserManager").invoke(luckPerms);
            userManager.getClass().getMethod("modifyUser", UUID.class, Consumer.class)
                    .invoke(userManager, player.getUniqueId(), (Consumer) user -> {
                        try {
                            user.getClass().getMethod("data").invoke(user)
                                .getClass().getMethod("add", Class.forName("me.lucko.luckperms.api.Node"))
                                .invoke(user.getClass().getMethod("data").invoke(user), 
                                        Class.forName("me.lucko.luckperms.api.Node$Builder").getMethod("build").invoke(
                                                Class.forName("me.lucko.luckperms.api.Node$Builder").getConstructor(String.class).newInstance(permission)
                                        )
                                );
                        } catch (Exception e) {
                            log.warning("LuckPerms не доступен для выдачи пермишена (inner): " + e.getMessage());
                        }
                    });
        } catch (Exception e) {
            log.warning("LuckPerms не доступен для выдачи пермишена: " + e.getMessage());
        }
    }

    private void grantReputation(Player player, RewardContainer.RewardReputation rep) {
        // Custom reputation system
        plugin.getEventBus().post(new com.horizont.quests.api.QuestEventBus.QuestEvent.Completed(
                player, null, Collections.emptyList()
        ));
    }

    private void grantTownyRewards(Player player, RewardContainer.RewardTowny towny) {
        try {
            Class<?> townyAPIClass = Class.forName("com.palmergames.bukkit.towny.TownyAPI");
            Object instance = townyAPIClass.getMethod("getInstance").invoke(null);
            Object universe = instance.getClass().getMethod("getTownyUniverse").invoke(instance);
            Object resident = universe.getClass().getMethod("getResident", UUID.class).invoke(universe, player.getUniqueId());
            if (resident != null) {
                Object town = resident.getClass().getMethod("getTown").invoke(resident);
                if (town != null) {
                    // Add claim blocks
                    if (towny.claimBlocks() > 0) {
                        town.getClass().getMethod("addBonusBlocks", int.class).invoke(town, towny.claimBlocks());
                    }
                    // Add nation reputation
                    if (towny.nationReputation() != null) {
                        Object nation = town.getClass().getMethod("getNation").invoke(town);
                        if (nation != null && towny.nationReputation().nation().equals(nation.getClass().getMethod("getName").invoke(nation))) {
                            nation.getClass().getMethod("addReputation", int.class).invoke(nation, towny.nationReputation().amount());
                        }
                    }
                    // Add to town bank
                    if (towny.townBank() > 0) {
                        town.getClass().getMethod("depositToTownBank", double.class).invoke(town, towny.townBank());
                    }
                }
            }
        } catch (Exception e) {
            log.warning("Towny не доступен для выдачи наград: " + e.getMessage());
        }
    }

    @FunctionalInterface
    private interface Consumer<T> {
        void accept(T t);
    }
}