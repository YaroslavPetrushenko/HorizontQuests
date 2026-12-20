package com.horizont.quests.event;

import com.horizont.quests.api.Quest;
import com.horizont.quests.api.Reward;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class QuestEventBus {
    private final List<Consumer<QuestEvent>> listeners = new CopyOnWriteArrayList<>();

    public void post(QuestEvent event) {
        listeners.forEach(listener -> {
            try {
                listener.accept(event);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
    }

    public void register(Consumer<QuestEvent> listener) {
        listeners.add(listener);
    }

    public void unregister(Consumer<QuestEvent> listener) {
        listeners.remove(listener);
    }

    public interface QuestEvent {
        Player getPlayer();
        Quest getQuest();

        class Started implements QuestEvent {
            private final Player player;
            private final Quest quest;
            public Started(Player player, Quest quest) { this.player = player; this.quest = quest; }
            @Override public Player getPlayer() { return player; }
            @Override public Quest getQuest() { return quest; }
        }

        class Completed implements QuestEvent {
            private final Player player;
            private final Quest quest;
            private final List<Reward> rewards;
            public Completed(Player player, Quest quest, List<Reward> rewards) { 
                this.player = player; this.quest = quest; this.rewards = rewards; 
            }
            @Override public Player getPlayer() { return player; }
            @Override public Quest getQuest() { return quest; }
            public List<Reward> getRewards() { return rewards; }
        }

        class Abandoned implements QuestEvent {
            private final Player player;
            private final Quest quest;
            public Abandoned(Player player, Quest quest) { this.player = player; this.quest = quest; }
            @Override public Player getPlayer() { return player; }
            @Override public Quest getQuest() { return quest; }
        }

        class ObjectiveProgress implements QuestEvent {
            private final Player player;
            private final Quest quest;
            private final com.horizont.quests.api.Objective objective;
            private final int currentAmount;
            public ObjectiveProgress(Player player, Quest quest, com.horizont.quests.api.Objective objective, int currentAmount) {
                this.player = player; this.quest = quest; this.objective = objective; this.currentAmount = currentAmount;
            }
            @Override public Player getPlayer() { return player; }
            @Override public Quest getQuest() { return quest; }
            public com.horizont.quests.api.Objective getObjective() { return objective; }
            public int getCurrentAmount() { return currentAmount; }
        }

        class ObjectiveCompleted implements QuestEvent {
            private final Player player;
            private final Quest quest;
            private final com.horizont.quests.api.Objective objective;
            public ObjectiveCompleted(Player player, Quest quest, com.horizont.quests.api.Objective objective) {
                this.player = player; this.quest = quest; this.objective = objective;
            }
            @Override public Player getPlayer() { return player; }
            @Override public Quest getQuest() { return quest; }
            public com.horizont.quests.api.Objective getObjective() { return objective; }
        }

        class Failed implements QuestEvent {
            private final Player player;
            private final Quest quest;
            private final String reason;
            public Failed(Player player, Quest quest, String reason) { this.player = player; this.quest = quest; this.reason = reason; }
            @Override public Player getPlayer() { return player; }
            @Override public Quest getQuest() { return quest; }
            public String getReason() { return reason; }
        }
    }
}