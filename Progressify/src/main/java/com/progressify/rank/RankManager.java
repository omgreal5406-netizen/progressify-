package com.progressify.rank;

import com.progressify.ProgressifyPlugin;
import com.progressify.storage.DatabaseManager;
import com.progressify.task.TaskManager;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class RankManager {
    public enum RankResult {
        SUCCESS, NO_NEXT_RANK, ALREADY_MAX, REQUIREMENTS_NOT_MET, LP_ERROR
    }

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final ProgressifyPlugin plugin;
    private final TaskManager taskManager;
    private final DatabaseManager database;
    private final List<String> ranks;
    private final Map<UUID, Integer> rankCache = new ConcurrentHashMap<>();

    public RankManager(ProgressifyPlugin plugin, TaskManager taskManager, DatabaseManager database) {
        this.plugin = plugin;
        this.taskManager = taskManager;
        this.database = database;
        this.ranks = plugin.getConfig().getStringList("ranks");
    }

    public List<String> getRanks() { return ranks; }

    public int getRankIndex(UUID uuid) {
        Integer cached = rankCache.get(uuid);
        return cached == null ? -1 : cached;
    }

    public String getRankName(UUID uuid) {
        int index = getRankIndex(uuid);
        if (index < 0 || index >= ranks.size()) return "Unranked";
        return displayName(ranks.get(index));
    }

    public String getNextRankName(UUID uuid) {
        int index = getRankIndex(uuid) + 1;
        if (index >= ranks.size()) return "Maxed";
        return displayName(ranks.get(index));
    }

    public static String displayName(String raw) {
        String[] words = raw.toLowerCase(Locale.ROOT).split("[_\\s-]+");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (sb.length() > 0) sb.append(" ");
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return sb.toString();
    }

    public void loadRankAsync(Player player) {
        try {
            LuckPerms lp = LuckPermsProvider.get();
            lp.getUserManager().loadUser(player.getUniqueId()).thenAccept(user -> {
                String primary = user.getPrimaryGroup();
                int index = -1;
                for (int i = 0; i < ranks.size(); i++) {
                    if (ranks.get(i).equalsIgnoreCase(primary)) {
                        index = i;
                        break;
                    }
                }
                int found = index;
                plugin.getServer().getScheduler().runTask(plugin, () -> rankCache.put(player.getUniqueId(), found));
            }).exceptionally(ex -> {
                plugin.getLogger().warning("Failed to load rank for " + player.getName() + ": " + ex.getMessage());
                return null;
            });
        } catch (Exception e) {
            plugin.getLogger().warning("LuckPerms not available: " + e.getMessage());
        }
    }

    public RankResult promote(Player player) {
        if (ranks.isEmpty()) return RankResult.LP_ERROR;
        int index = getRankIndex(player.getUniqueId());
        int next = index + 1;
        if (next >= ranks.size()) return index < 0 ? RankResult.NO_NEXT_RANK : RankResult.ALREADY_MAX;
        if (!taskManager.hasCompletedAll(player)) return RankResult.REQUIREMENTS_NOT_MET;

        String newRank = ranks.get(next);
        String oldRank = index >= 0 ? ranks.get(index) : null;

        try {
            LuckPerms lp = LuckPermsProvider.get();
            lp.getUserManager().loadUser(player.getUniqueId()).thenCompose(user -> {
                CompletableFuture<Void> future = new CompletableFuture<>();
                lp.getUserManager().saveUser(user).thenRun(() -> {
                    if (oldRank != null) {
                        user.data().remove(Node.builder("group." + oldRank).build());
                    }
                    user.data().add(Node.builder("group." + newRank).build());
                    user.setPrimaryGroup(newRank);
                    lp.getUserManager().saveUser(user).whenComplete((v, err) -> {
                        if (err != null) {
                            future.completeExceptionally(err);
                        } else {
                            future.complete(null);
                        }
                    });
                }).exceptionally(ex -> {
                    future.completeExceptionally(ex);
                    return null;
                });
                return future;
            }).whenComplete((v, err) -> {
                if (err != null) {
                    plugin.getLogger().warning("Rank promotion failed for " + player.getName() + ": " + err.getMessage());
                    return;
                }
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    rankCache.put(player.getUniqueId(), next);
                    database.recordRankHistory(player.getUniqueId(), oldRank, newRank);
                    onRankUp(player, newRank);
                });
            });
        } catch (Exception e) {
            plugin.getLogger().warning("LuckPerms promotion error: " + e.getMessage());
            return RankResult.LP_ERROR;
        }
        return RankResult.SUCCESS;
    }

    private void onRankUp(Player player, String newRank) {
        String rankDisplay = displayName(newRank);

        String soundName = plugin.getConfig().getString("settings.rankup.sound", "ENTITY_PLAYER_LEVELUP");
        try {
            player.playSound(player.getLocation(), Sound.valueOf(soundName), 1.0f, 1.0f);
        } catch (IllegalArgumentException e) {
            player.playSound(player.getLocation(), soundName, 1.0f, 1.0f);
        }

        String title = plugin.getConfig().getString("settings.rankup.title", "<gradient:#FFE066:#FB8500>ʀᴀɴᴋ ᴜᴘ!</gradient>");
        String subtitle = plugin.getConfig().getString("settings.rankup.subtitle",
            "<white>You are now <gold>" + rankDisplay);
        player.showTitle(Title.title(
            MM.deserialize(title),
            MM.deserialize(subtitle),
            Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(2), Duration.ofMillis(500))
        ));

        String message = plugin.getConfig().getString("settings.rankup.message",
            "<green>You advanced to <gold>" + rankDisplay + "<green>!");
        player.sendMessage(MM.deserialize(message));
        plugin.getLogger().info(player.getName() + " ranked up to " + rankDisplay);
    }
}
