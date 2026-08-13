package com.progressify.api;

import com.progressify.model.Screen;
import com.progressify.model.ScreenElement;
import com.progressify.model.TaskType;
import org.bukkit.entity.Player;

import java.util.function.Function;

public interface ProgressifyAPI {
    void openScreen(Player player, String screenId);
    void registerPlaceholder(String identifier, Function<Player, String> resolver);
    void unregisterPlaceholder(String identifier);
    Screen getScreen(String id);
    Screen createScreen(String id, String title);
    boolean deleteScreen(String id);
    void reloadScreens();
    void addDynamicButton(String screenId, ScreenElement button);

    long getTaskProgress(Player player, String taskId);
    int getTaskTarget(String taskId);
    boolean isTaskCompleted(Player player, String taskId);
    void addTaskProgress(Player player, String taskId, long amount);
    boolean registerTask(String id, String category, TaskType type, String filter, int target);
    boolean unregisterTask(String id);
    String getRank(Player player);
    String getNextRank(Player player);
    double getOverallPercent(Player player);
    int getCompletedCount(Player player);
    int getTotalTasks();
    double getCategoryPercent(Player player, String category);
    boolean promote(Player player);
}
