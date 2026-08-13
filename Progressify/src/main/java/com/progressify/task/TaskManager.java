package com.progressify.task;

import com.progressify.ProgressifyPlugin;
import com.progressify.hook.VaultHook;
import com.progressify.model.Screen;
import com.progressify.model.ScreenElement;
import com.progressify.model.TaskType;
import com.progressify.storage.DatabaseManager;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class TaskManager {
    private final ProgressifyPlugin plugin;
    private final DatabaseManager database;
    private final ConcurrentMap<UUID, PlayerProgress> cache = new ConcurrentHashMap<>();
    private final Map<String, RegisteredTask> registry = new ConcurrentHashMap<>();
    private final Map<TaskType, List<RegisteredTask>> byType = new EnumMap<>(TaskType.class);
    private VaultHook vaultHook;

    public TaskManager(ProgressifyPlugin plugin, DatabaseManager database) {
        this.plugin = plugin;
        this.database = database;
        for (TaskType type : TaskType.values()) {
            byType.put(type, new ArrayList<>());
        }
    }

    public void setVaultHook(VaultHook vaultHook) { this.vaultHook = vaultHook; }

    public void reload() {
        registry.clear();
        byType.forEach((k, v) -> v.clear());
        for (Screen screen : plugin.getScreenStorage().getAllScreens()) {
            registerScreen(screen);
        }
        loadDynamicTasks();
        plugin.getLogger().info("Registered " + registry.size() + " tracked tasks.");
    }

    private void loadDynamicTasks() {
        File file = new File(plugin.getDataFolder(), "tasks.yml");
        if (!file.exists()) return;
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        List<?> list = config.getList("tasks");
        if (list == null) return;
        int added = 0;
        for (Object obj : list) {
            if (!(obj instanceof Map<?, ?> map)) continue;
            Object idObj = map.get("id");
            Object typeObj = map.get("type");
            if (idObj == null || typeObj == null) continue;
            String id = String.valueOf(idObj);
            String category = map.get("category") != null ? String.valueOf(map.get("category")) : "misc";
            String filter = map.get("filter") != null ? String.valueOf(map.get("filter")) : "*";
            int target = map.get("target") instanceof Number n ? n.intValue() : 1;
            TaskType type;
            try {
                type = TaskType.valueOf(String.valueOf(typeObj).toUpperCase());
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("tasks.yml: unknown task type '" + typeObj + "' for task '" + id + "'.");
                continue;
            }
            if (registerTask(id, category, type, filter, target)) {
                added++;
            }
        }
        if (added > 0) {
            plugin.getLogger().info("Loaded " + added + " dynamic task(s) from tasks.yml.");
        }
    }

    public boolean registerTask(String id, String category, TaskType type, String filter, int target) {
        if (id == null || id.isEmpty()) return false;
        if (registry.containsKey(id)) {
            plugin.getLogger().warning("tasks.yml: duplicate task id '" + id + "' skipped.");
            return false;
        }
        RegisteredTask task = new RegisteredTask(id, category, type, filter, Math.max(1, target));
        registry.put(id, task);
        byType.get(type).add(task);
        return true;
    }

    public boolean unregisterTask(String id) {
        RegisteredTask task = registry.remove(id);
        if (task == null) return false;
        byType.get(task.getType()).remove(task);
        return true;
    }

    private void registerScreen(Screen screen) {
        for (ScreenElement element : screen.getElements()) {
            if (!element.isTask()) continue;
            TaskType type;
            try {
                type = TaskType.valueOf(element.getTaskType().toUpperCase());
            } catch (IllegalArgumentException e) {
                continue;
            }
            int target = Math.max(1, element.getTaskTarget());
            RegisteredTask task = new RegisteredTask(element.getId(), screen.getId(), type, element.getTaskFilter(), target);
            registry.put(task.getId(), task);
            byType.get(type).add(task);
        }
    }

    public void onJoin(Player player) {
        UUID uuid = player.getUniqueId();
        PlayerProgress progress = new PlayerProgress(uuid);
        cache.put(uuid, progress);
        if (vaultHook != null && vaultHook.isEnabled()) {
            progress.setLastBalance(vaultHook.getBalance(player));
        }
        database.loadPlayerProgress(uuid, loaded -> {
            PlayerProgress current = cache.get(uuid);
            if (current == null) return;
            loaded.forEach((taskId, value) -> current.set(taskId, value));
        });
    }

    public void onQuit(Player player) {
        PlayerProgress progress = cache.remove(player.getUniqueId());
        if (progress == null) return;
        applyPlaytime(player, progress);
        flush(progress);
    }

    public PlayerProgress getProgress(Player player) {
        return cache.computeIfAbsent(player.getUniqueId(), PlayerProgress::new);
    }

    public RegisteredTask getRegisteredTask(String taskId) {
        return registry.get(taskId);
    }

    public long getProgress(Player player, String taskId) {
        return getProgress(player).get(taskId);
    }

    public int getTarget(String taskId) {
        RegisteredTask task = registry.get(taskId);
        return task == null ? 0 : task.getTarget();
    }

    public boolean isCompleted(Player player, String taskId) {
        RegisteredTask task = registry.get(taskId);
        if (task == null) return false;
        return getProgress(player).get(taskId) >= task.getTarget();
    }

    public void addTaskProgress(Player player, String taskId, long amount) {
        RegisteredTask task = registry.get(taskId);
        if (task == null) return;
        getProgress(player).add(taskId, amount, task.getTarget());
    }

    public void incrementForType(Player player, TaskType type, String filter, long amount) {
        if (amount <= 0) return;
        PlayerProgress progress = getProgress(player);
        for (RegisteredTask task : byType.get(type)) {
            if (task.matches(filter)) {
                progress.add(task.getId(), amount, task.getTarget());
            }
        }
    }

    public int getCompletedCount(Player player) {
        PlayerProgress progress = getProgress(player);
        int count = 0;
        for (RegisteredTask task : registry.values()) {
            if (progress.get(task.getId()) >= task.getTarget()) count++;
        }
        return count;
    }

    public int getTotalTasks() {
        return registry.size();
    }

    public double getOverallPercent(Player player) {
        int total = registry.size();
        if (total == 0) return 0.0;
        return (getCompletedCount(player) * 100.0) / total;
    }

    public double getCategoryPercent(Player player, String category) {
        List<RegisteredTask> tasks = tasksInCategory(category);
        if (tasks.isEmpty()) return 0.0;
        return (getCategoryCompletedCount(player, category) * 100.0) / tasks.size();
    }

    public int getCategoryTaskCount(String category) {
        return tasksInCategory(category).size();
    }

    public int getCategoryCompletedCount(Player player, String category) {
        PlayerProgress progress = getProgress(player);
        int completed = 0;
        for (RegisteredTask task : tasksInCategory(category)) {
            if (progress.get(task.getId()) >= task.getTarget()) completed++;
        }
        return completed;
    }

    private List<RegisteredTask> tasksInCategory(String category) {
        List<RegisteredTask> tasks = new ArrayList<>();
        for (RegisteredTask task : registry.values()) {
            if (task.getCategory().equalsIgnoreCase(category)) tasks.add(task);
        }
        return tasks;
    }

    public boolean hasCompletedAll(Player player) {
        PlayerProgress progress = getProgress(player);
        for (RegisteredTask task : registry.values()) {
            if (progress.get(task.getId()) < task.getTarget()) return false;
        }
        return true;
    }

    public void applyPlaytime(Player player, PlayerProgress progress) {
        long elapsed = (System.currentTimeMillis() - progress.getPlaytimeStart()) / 1000L;
        progress.resetPlaytimeStart();
        if (elapsed > 0) {
            incrementForType(player, TaskType.PLAYTIME, "*", elapsed);
        }
    }

    public void checkEconomy() {
        if (vaultHook == null || !vaultHook.isEnabled()) return;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            PlayerProgress progress = getProgress(player);
            double current = vaultHook.getBalance(player);
            double last = progress.getLastBalance();
            if (current > last) {
                incrementForType(player, TaskType.MONEY_EARNED, "*", Math.round(current - last));
            }
            progress.setLastBalance(current);
        }
    }

    public void flushAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            PlayerProgress progress = cache.get(player.getUniqueId());
            if (progress != null) flush(progress);
        }
    }

    private void flush(PlayerProgress progress) {
        if (!progress.isDirty()) return;
        Map<String, Long> snapshot = new HashMap<>();
        progress.getProgress().forEach((taskId, value) -> snapshot.put(taskId, value.get()));
        progress.setDirty(false);
        database.savePlayerProgress(progress.getUuid(), snapshot);
    }

    public List<RegisteredTask> getTasks() {
        return new ArrayList<>(registry.values());
    }
}
