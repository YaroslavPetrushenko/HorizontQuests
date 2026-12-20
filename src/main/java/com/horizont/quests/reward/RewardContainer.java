package com.horizont.quests.reward;

import com.horizont.quests.api.Reward;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RewardContainer {
    private double money = 0;
    private int experience = 0;
    private List<RewardItem> items = new ArrayList<>();
    private List<RewardItemCustom> itemsCustom = new ArrayList<>();
    private List<String> commands = new ArrayList<>();
    private List<String> permissions = new ArrayList<>();
    private RewardReputation reputation;
    private RewardTowny towny;
    private List<RewardCustomCommand> customCommands = new ArrayList<>();

    public static RewardContainer empty() {
        return new RewardContainer();
    }

    public RewardContainer money(double amount) {
        this.money = amount;
        return this;
    }

    public RewardContainer experience(int amount) {
        this.experience = amount;
        return this;
    }

    public RewardContainer addItem(RewardItem item) {
        this.items.add(item);
        return this;
    }

    public RewardContainer addCustomItem(RewardItemCustom item) {
        this.itemsCustom.add(item);
        return this;
    }

    public RewardContainer addCommand(String command) {
        this.commands.add(command);
        return this;
    }

    public RewardContainer addPermission(String permission) {
        this.permissions.add(permission);
        return this;
    }

    public RewardContainer reputation(RewardReputation reputation) {
        this.reputation = reputation;
        return this;
    }

    public RewardContainer towny(RewardTowny towny) {
        this.towny = towny;
        return this;
    }

    public RewardContainer addCustomCommand(RewardCustomCommand command) {
        this.customCommands.add(command);
        return this;
    }

    public double getMoney() { return money; }
    public int getExperience() { return experience; }
    public List<RewardItem> getItems() { return items; }
    public List<RewardItemCustom> getItemsCustom() { return itemsCustom; }
    public List<String> getCommands() { return commands; }
    public List<String> getPermissions() { return permissions; }
    public RewardReputation getReputation() { return reputation; }
    public RewardTowny getTowny() { return towny; }
    public List<RewardCustomCommand> getCustomCommands() { return customCommands; }

    public boolean hasRewards() {
        return money > 0 || experience > 0 || !items.isEmpty() || !itemsCustom.isEmpty() 
                || !commands.isEmpty() || !permissions.isEmpty() 
                || reputation != null || towny != null || !customCommands.isEmpty();
    }

    public record RewardItem(String itemId, int amount) {}
    public record RewardItemCustom(String itemId, int amount, String nbt) {}
    public record RewardReputation(String faction, int amount) {}
    public record RewardTowny(int claimBlocks, NationRep nationReputation, double townBank) {
        public record NationRep(String nation, int amount) {}
    }
    public record RewardCustomCommand(String command, boolean console) {}
}