package com.horizont.quests.core;

import com.horizont.quests.HorizontQuests;
import com.horizont.quests.api.Quest;
import com.horizont.quests.api.Quest.QuestCategory;
import org.bukkit.Location;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

public class QuestBoardManager {
    private final HorizontQuests plugin;
    private final Logger log = Logger.getLogger("HorizontQuests.QuestBoardManager");
    private final Map<String, QuestBoard> boards = new ConcurrentHashMap<>();

    public QuestBoardManager(HorizontQuests plugin) {
        this.plugin = plugin;
    }

    public void createBoard(String name, Location location, QuestCategory category) {
        String id = "board_" + name.toLowerCase().replace(" ", "_");
        QuestBoard board = new QuestBoard(id, name, location, category);
        boards.put(id, board);
        log.info("§aСоздана доска квестов: " + name + " (" + id + ")");
    }

    public QuestBoard getBoard(String id) {
        return boards.get(id);
    }

    public Collection<QuestBoard> getAllBoards() {
        return Collections.unmodifiableCollection(boards.values());
    }

    public void refreshAllBoards() {
        for (QuestBoard board : boards.values()) {
            board.refresh();
        }
    }

    public void loadAllBoards() {
        // Load from database
    }

    public void saveAll() {
        // Save to database
    }

    public record QuestBoard(
            String id,
            String name,
            Location location,
            QuestCategory category,
            List<String> questIds
    ) {
        public QuestBoard(String id, String name, Location location, QuestCategory category) {
            this(id, name, location, category, new ArrayList<>());
        }

        public void addQuest(String questId) {
            if (!questIds.contains(questId)) questIds.add(questId);
        }

        public void removeQuest(String questId) {
            questIds.remove(questId);
        }

        public void refresh() {
            // Update hologram/sign display
        }
    }
}