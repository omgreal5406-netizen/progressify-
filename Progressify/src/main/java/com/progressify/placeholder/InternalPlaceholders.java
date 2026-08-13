package com.progressify.placeholder;

import com.progressify.ProgressifyPlugin;
import com.progressify.rank.RankManager;
import com.progressify.task.TaskManager;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class InternalPlaceholders extends PlaceholderExpansion {
    private final ProgressifyPlugin plugin;

    public InternalPlaceholders(ProgressifyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "progressify";
    }

    @Override
    public @NotNull String getAuthor() {
        return "Progressify";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return "";
        TaskManager tasks = plugin.getTaskManager();
        RankManager ranks = plugin.getRankManager();

        if (params.equals("rank")) return ranks.getRankName(player.getUniqueId());
        if (params.equals("next_rank")) return ranks.getNextRankName(player.getUniqueId());
        if (params.equals("percent")) return String.format("%.0f", tasks.getOverallPercent(player));
        if (params.equals("completed")) return String.valueOf(tasks.getCompletedCount(player));
        if (params.equals("total")) return String.valueOf(tasks.getTotalTasks());

        if (params.equals("bar")) {
            return bar(tasks.getOverallPercent(player));
        }

        if (params.startsWith("category_")) {
            String category = params.substring("category_".length());
            return String.format("%.0f", tasks.getCategoryPercent(player, category));
        }

        if (params.startsWith("task_")) {
            String rest = params.substring("task_".length());
            String taskId = rest;
            String suffix = null;
            if (rest.endsWith("_progress")) {
                taskId = rest.substring(0, rest.length() - "_progress".length());
                suffix = "progress";
            } else if (rest.endsWith("_target")) {
                taskId = rest.substring(0, rest.length() - "_target".length());
                suffix = "target";
            }
            if (tasks.getRegisteredTask(taskId) == null) return "";
            long progress = tasks.getProgress(player, taskId);
            int target = tasks.getTarget(taskId);
            if ("progress".equals(suffix)) return String.valueOf(progress);
            if ("target".equals(suffix)) return String.valueOf(target);
            return progress + "/" + target;
        }

        return null;
    }

    private static String bar(double percent) {
        int filled = (int) Math.round(percent / 5.0);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 20; i++) {
            sb.append(i < filled ? "█" : "░");
        }
        return sb.toString();
    }
}
