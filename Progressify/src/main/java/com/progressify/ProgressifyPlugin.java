package com.progressify;

import com.progressify.api.ProgressifyAPI;
import com.progressify.api.ProgressifyProvider;
import com.progressify.command.ProgressifyCommand;
import com.progressify.editor.EditorSession;
import com.progressify.hook.VaultHook;
import com.progressify.listener.ActionHandler;
import com.progressify.listener.PlayerListener;
import com.progressify.listener.TaskListener;
import com.progressify.menu.MenuSession;
import com.progressify.menu.SessionManager;
import com.progressify.model.ActionType;
import com.progressify.model.ClickAction;
import com.progressify.model.ElementType;
import com.progressify.model.LayoutType;
import com.progressify.model.Screen;
import com.progressify.model.ScreenElement;
import com.progressify.model.TaskType;
import com.progressify.placeholder.PlaceholderManager;
import com.progressify.rank.RankManager;
import com.progressify.rendering.ScreenRenderer;
import com.progressify.storage.DatabaseManager;
import com.progressify.storage.YamlScreenStorage;
import com.progressify.task.TaskManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class ProgressifyPlugin extends JavaPlugin implements ProgressifyAPI {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private YamlScreenStorage screenStorage;
    private SessionManager sessionManager;
    private PlaceholderManager placeholderManager;
    private ScreenRenderer screenRenderer;
    private DatabaseManager database;
    private TaskManager taskManager;
    private RankManager rankManager;
    private VaultHook vaultHook;
    private int maxElementsPerPage;
    private int flushInterval;
    private int playtimeInterval;
    private final Map<UUID, EditorSession> editorSessions = new ConcurrentHashMap<>();
    private final Map<String, Function<Player, String>> dynamicPlaceholders = new ConcurrentHashMap<>();
    private final Set<String> usedTaskIds = new HashSet<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();
        saveResource("tasks.yml", false);
        this.maxElementsPerPage = getConfig().getInt("settings.max-elements-per-page", 12);
        this.flushInterval = getConfig().getInt("settings.flush-interval-seconds", 30);
        this.playtimeInterval = getConfig().getInt("settings.playtime-interval-seconds", 60);

        this.screenStorage = new YamlScreenStorage(this);
        this.sessionManager = new SessionManager();
        this.placeholderManager = new PlaceholderManager(this);
        this.database = new DatabaseManager(this);
        this.database.init();
        this.taskManager = new TaskManager(this, database);
        this.vaultHook = new VaultHook(this);
        this.taskManager.setVaultHook(vaultHook);
        this.rankManager = new RankManager(this, taskManager, database);
        this.screenRenderer = new ScreenRenderer(this, placeholderManager);

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new ActionHandler(this), this);
        getServer().getPluginManager().registerEvents(new TaskListener(this), this);

        PluginCommand command = getCommand("progressify");
        if (command != null) {
            ProgressifyCommand executor = new ProgressifyCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        PluginCommand levelup = getCommand("levelup");
        if (levelup != null) {
            levelup.setExecutor((sender, cmd, label, args) -> {
                if (!(sender instanceof Player player)) {
                    sender.sendMessage(MM.deserialize("<red>Only players can open the level up menu."));
                    return true;
                }
                openScreen(player, "levelup");
                return true;
            });
        }

        placeholderManager.registerInternalPlaceholders();
        ProgressifyProvider.setAPI(this);

        createDefaultScreen();
        taskManager.reload();

        startSchedulers();

        getLogger().info("Progressify v" + getDescription().getVersion() + " enabled.");
        getLogger().info("Screens directory: " + getDataFolder() + "/screens");
        getLogger().info("Loaded " + screenStorage.getAllScreens().size() + " screens.");
        getLogger().info("Tracked tasks: " + taskManager.getTotalTasks());
    }

    @Override
    public void onDisable() {
        taskManager.flushAll();
        database.shutdown();
        editorSessions.clear();
        getLogger().info("Progressify disabled.");
    }

    private void startSchedulers() {
        getServer().getScheduler().runTaskTimerAsynchronously(this, () -> {
            taskManager.checkEconomy();
        }, 20L * 30, 20L * Math.max(10, flushInterval));

        getServer().getScheduler().runTaskTimerAsynchronously(this, taskManager::flushAll,
            20L * flushInterval, 20L * Math.max(10, flushInterval));

        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : getServer().getOnlinePlayers()) {
                taskManager.applyPlaytime(player, taskManager.getProgress(player));
            }
        }, 20L * playtimeInterval, 20L * playtimeInterval);
    }

    private void createDefaultScreen() {
        if (screenStorage.getScreen("levelup") != null) return;
        usedTaskIds.clear();

        Screen screen = new Screen("levelup",
            "<gradient:#FFE066:#FFB703:#FB8500:#D62828>ʟᴇᴠᴇʟ ᴜᴘ");
        screen.setLayout(LayoutType.TWO_COLUMN);

        ScreenElement rankLine = new ScreenElement(ElementType.PLACEHOLDER_TEXT,
            "<white>%progressify_rank% <dark_gray>➜ <white>%progressify_next_rank%");
        screen.getElements().add(rankLine);

        ScreenElement progressText = new ScreenElement(ElementType.PLACEHOLDER_TEXT,
            "<gray>Overall Progress: <yellow>%progressify_percent%<gray>%");
        screen.getElements().add(progressText);

        ScreenElement progressBar = new ScreenElement(ElementType.PROGRESS_BAR, "");
        progressBar.setPlaceholder("%progressify_percent%");
        screen.getElements().add(progressBar);

        addCategoryButton(screen, "COMPASS", "<gradient:#6DD5FA:#2980B9>ᴇxᴘʟᴏʀᴀᴛɪᴏɴ</gradient>", "exploration");
        addCategoryButton(screen, "NETHERITE_PICKAXE", "<gradient:#D7DDE8:#5B86E5>ᴍɪɴɪɴɢ</gradient>", "mining");
        addCategoryButton(screen, "GOLDEN_CARROT", "<gradient:#F9D976:#F39F86>ꜰᴀʀᴍɪɴɢ</gradient>", "farming");
        addCategoryButton(screen, "NETHERITE_SWORD", "<gradient:#FF512F:#DD2476>ᴄᴏᴍʙᴀᴛ</gradient>", "combat");
        addCategoryButton(screen, "CRAFTING_TABLE", "<gradient:#E0E0E0:#9E9E9E>ᴄʀᴀꜰᴛɪɴɢ</gradient>", "crafting");
        addCategoryButton(screen, "EMERALD", "<gradient:#F7971E:#FFD200>ᴇᴄᴏɴᴏᴍʏ</gradient>", "economy");

        ScreenElement rankUp = new ScreenElement(ElementType.BUTTON,
            "<gradient:#FFF6B7:#F6416C>ʀᴀɴᴋ ᴜᴘ</gradient>");
        rankUp.setIcon("BEACON");
        rankUp.setAction(new ClickAction(ActionType.RANK_UP, ""));
        screen.getElements().add(rankUp);

        screenStorage.saveScreen(screen);
        getLogger().info("Created default 'levelup' screen.");

        createTaskScreens();
    }

    private void addCategoryButton(Screen screen, String icon, String text, String targetScreen) {
        ScreenElement button = new ScreenElement(ElementType.BUTTON, text);
        button.setIcon(icon);
        button.setAction(new ClickAction(ActionType.OPEN_SCREEN, targetScreen));
        screen.getElements().add(button);
    }

    private void addTask(Screen screen, String icon, String text, TaskType type, String filter, int target) {
        ScreenElement task = new ScreenElement(ElementType.BUTTON, text);
        task.setIcon(icon);
        task.setId(uniqueTaskId(icon.toLowerCase(), target));
        task.setTaskType(type.name());
        task.setTaskFilter(filter);
        task.setTaskTarget(target);
        screen.getElements().add(task);
    }

    private String uniqueTaskId(String base, int target) {
        String id = base + "_" + target;
        int n = 2;
        while (usedTaskIds.contains(id)) {
            id = base + "_" + target + "_" + n;
            n++;
        }
        usedTaskIds.add(id);
        return id;
    }

    private void addSubheading(Screen screen, String text) {
        ScreenElement heading = new ScreenElement(ElementType.TEXT, "<dark_gray><bold>── <white>" + text + " <dark_gray>──</bold>");
        screen.getElements().add(heading);
    }

    private void createTaskScreens() {
        createExplorationScreen();
        createMiningScreen();
        createFarmingScreen();
        createCombatScreen();
        createCraftingScreen();
        createEconomyScreen();
        createRankupScreen();
    }

    private void createExplorationScreen() {
        if (screenStorage.getScreen("exploration") != null) return;
        Screen screen = new Screen("exploration",
            "<gradient:#6DD5FA:#2980B9>ᴇxᴘʟᴏʀᴀᴛɪᴏɴ");
        screen.setLayout(LayoutType.SINGLE_COLUMN);
        addTask(screen, "LEATHER_BOOTS", "ᴡᴀʟᴋ 2,000 ʙʟᴏᴄᴋꜱ", TaskType.DISTANCE_WALKED, "*", 2000);
        addTask(screen, "COMPASS", "ᴅɪꜱᴄᴏᴠᴇʀ 1 ꜱᴛʀᴜᴄᴛᴜʀᴇ", TaskType.STRUCTURE_DISCOVER, "*", 1);
        addTask(screen, "OAK_BOAT", "ᴛʀᴀᴠᴇʟ 1,000 ʙʟᴏᴄᴋꜱ ʙʏ ʙᴏᴀᴛ", TaskType.DISTANCE_BOAT, "*", 1000);
        addTask(screen, "CLOCK", "ᴘʟᴀʏ ꜰᴏʀ 20 ʜᴏᴜʀꜱ", TaskType.PLAYTIME, "*", 72000);
        screenStorage.saveScreen(screen);
        getLogger().info("Created 'exploration' screen.");
    }

    private void createMiningScreen() {
        if (screenStorage.getScreen("mining") != null) return;
        Screen screen = new Screen("mining",
            "<gradient:#D7DDE8:#5B86E5>ᴍɪɴɪɴɢ");
        screen.setLayout(LayoutType.SINGLE_COLUMN);
        addTask(screen, "STONE", "ᴍɪɴᴇ 1,000 ꜱᴛᴏɴᴇ", TaskType.BLOCK_BREAK, "STONE", 1000);
        addTask(screen, "COAL_ORE", "ᴍɪɴᴇ 100 ᴄᴏᴀʟ ᴏʀᴇ", TaskType.BLOCK_BREAK, "COAL_ORE", 100);
        addTask(screen, "COPPER_ORE", "ᴍɪɴᴇ 80 ᴄᴏᴘᴘᴇʀ ᴏʀᴇ", TaskType.BLOCK_BREAK, "COPPER_ORE", 80);
        addTask(screen, "IRON_ORE", "ᴍɪɴᴇ 60 ɪʀᴏɴ ᴏʀᴇ", TaskType.BLOCK_BREAK, "IRON_ORE", 60);
        addTask(screen, "GOLD_ORE", "ᴍɪɴᴇ 40 ɢᴏʟᴅ ᴏʀᴇ", TaskType.BLOCK_BREAK, "GOLD_ORE", 40);
        addTask(screen, "REDSTONE_ORE", "ᴍɪɴᴇ 70 ʀᴇᴅꜱᴛᴏɴᴇ ᴏʀᴇ", TaskType.BLOCK_BREAK, "REDSTONE_ORE", 70);
        addTask(screen, "LAPIS_ORE", "ᴍɪɴᴇ 50 ʟᴀᴘɪꜱ ᴏʀᴇ", TaskType.BLOCK_BREAK, "LAPIS_ORE", 50);
        addTask(screen, "DIAMOND_ORE", "ᴍɪɴᴇ 10 ᴅɪᴀᴍᴏɴᴅ ᴏʀᴇ", TaskType.BLOCK_BREAK, "DIAMOND_ORE", 10);
        addTask(screen, "GRANITE", "ᴍɪɴᴇ 50 ɢʀᴀɴɪᴛᴇ", TaskType.BLOCK_BREAK, "GRANITE", 50);
        addTask(screen, "DIORITE", "ᴍɪɴᴇ 50 ᴅɪᴏʀɪᴛᴇ", TaskType.BLOCK_BREAK, "DIORITE", 50);
        addTask(screen, "ANDESITE", "ᴍɪɴᴇ 50 ᴀɴᴅᴇꜱɪᴛᴇ", TaskType.BLOCK_BREAK, "ANDESITE", 50);
        addTask(screen, "GRAVEL", "ᴍɪɴᴇ 50 ɢʀᴀᴠᴇʟ", TaskType.BLOCK_BREAK, "GRAVEL", 50);
        addTask(screen, "OBSIDIAN", "ᴍɪɴᴇ 14 ᴏʙꜱɪᴅɪᴀɴ", TaskType.BLOCK_BREAK, "OBSIDIAN", 14);
        screenStorage.saveScreen(screen);
        getLogger().info("Created 'mining' screen.");
    }

    private void createFarmingScreen() {
        if (screenStorage.getScreen("farming") != null) return;
        Screen screen = new Screen("farming",
            "<gradient:#F9D976:#F39F86>ꜰᴀʀᴍɪɴɢ");
        screen.setLayout(LayoutType.SINGLE_COLUMN);

        addSubheading(screen, "Crops");
        addTask(screen, "OAK_SAPLING", "ᴘʟᴀɴᴛ 10 ꜱᴀᴘʟɪɴɢꜱ",
            TaskType.BLOCK_PLACE, "OAK_SAPLING,SPRUCE_SAPLING,BIRCH_SAPLING,JUNGLE_SAPLING,ACACIA_SAPLING,DARK_OAK_SAPLING,CHERRY_SAPLING", 10);
        addTask(screen, "WHEAT_SEEDS", "ᴘʟᴀɴᴛ 30 ᴡʜᴇᴀᴛ ꜱᴇᴇᴅꜱ", TaskType.BLOCK_PLACE, "WHEAT", 30);
        addTask(screen, "CARROT", "ᴘʟᴀɴᴛ 30 ᴄᴀʀʀᴏᴛꜱ", TaskType.BLOCK_PLACE, "CARROTS", 30);
        addTask(screen, "POTATO", "ᴘʟᴀɴᴛ 30 ᴘᴏᴛᴀᴛᴏᴇꜱ", TaskType.BLOCK_PLACE, "POTATOES", 30);
        addTask(screen, "MELON_SEEDS", "ᴘʟᴀɴᴛ 10 ᴍᴇʟᴏɴ ꜱᴇᴇᴅꜱ", TaskType.BLOCK_PLACE, "MELON_STEM", 10);
        addTask(screen, "PUMPKIN_SEEDS", "ᴘʟᴀɴᴛ 10 ᴘᴜᴍᴘᴋɪɴ ꜱᴇᴇᴅꜱ", TaskType.BLOCK_PLACE, "PUMPKIN_STEM", 10);

        screen.getElements().add(new ScreenElement(ElementType.SEPARATOR, ""));

        addSubheading(screen, "Animals & Fishing");
        addTask(screen, "WHEAT", "ʙʀᴇᴇᴅ 14 ᴀɴɪᴍᴀʟꜱ", TaskType.ANIMAL_BREED, "ANIMAL", 14);
        addTask(screen, "FISHING_ROD", "ᴄᴀᴛᴄʜ 30 ꜰɪꜱʜ", TaskType.FISH_CAUGHT, "*", 30);

        screenStorage.saveScreen(screen);
        getLogger().info("Created 'farming' screen.");
    }

    private void createCombatScreen() {
        if (screenStorage.getScreen("combat") != null) return;
        Screen screen = new Screen("combat",
            "<gradient:#FF512F:#DD2476>ᴄᴏᴍʙᴀᴛ");
        screen.setLayout(LayoutType.SINGLE_COLUMN);
        addTask(screen, "IRON_SWORD", "ᴋɪʟʟ 450 ʜᴏꜱᴛɪʟᴇ ᴍᴏʙꜱ", TaskType.MOB_KILL, "HOSTILE", 450);
        addTask(screen, "ZOMBIE_HEAD", "ᴋɪʟʟ 50 ᴢᴏᴍʙɪᴇꜱ", TaskType.MOB_KILL, "ZOMBIE", 50);
        addTask(screen, "SKELETON_SKULL", "ᴋɪʟʟ 40 ꜱᴋᴇʟᴇᴛᴏɴꜱ", TaskType.MOB_KILL, "SKELETON", 40);
        addTask(screen, "SPIDER_EYE", "ᴋɪʟʟ 30 ꜱᴘɪᴅᴇʀꜱ", TaskType.MOB_KILL, "SPIDER", 30);
        addTask(screen, "CREEPER_HEAD", "ᴋɪʟʟ 20 ᴄʀᴇᴇᴘᴇʀꜱ", TaskType.MOB_KILL, "CREEPER", 20);
        addTask(screen, "BLAZE_ROD", "ᴋɪʟʟ 3 ʙʟᴀᴢᴇꜱ", TaskType.MOB_KILL, "BLAZE", 3);
        screenStorage.saveScreen(screen);
        getLogger().info("Created 'combat' screen.");
    }

    private void createCraftingScreen() {
        if (screenStorage.getScreen("crafting") != null) return;
        Screen screen = new Screen("crafting",
            "<gradient:#E0E0E0:#9E9E9E>ᴄʀᴀꜰᴛɪɴɢ");
        screen.setLayout(LayoutType.SINGLE_COLUMN);
        addTask(screen, "IRON_CHESTPLATE", "ᴄʀᴀꜰᴛ ꜰᴜʟʟ ɪʀᴏɴ ᴀʀᴍᴏʀ",
            TaskType.ITEM_CRAFT, "IRON_HELMET,IRON_CHESTPLATE,IRON_LEGGINGS,IRON_BOOTS", 4);
        addTask(screen, "IRON_PICKAXE", "ᴄʀᴀꜰᴛ ꜰᴜʟʟ ɪʀᴏɴ ᴛᴏᴏʟꜱ",
            TaskType.ITEM_CRAFT, "IRON_PICKAXE,IRON_AXE,IRON_SHOVEL,IRON_HOE,IRON_SWORD", 5);
        addTask(screen, "STICK", "ᴄʀᴀꜰᴛ 40 ꜱᴛɪᴄᴋꜱ", TaskType.ITEM_CRAFT, "STICK", 40);
        addTask(screen, "CHEST", "ᴄʀᴀꜰᴛ 10 ᴄʜᴇꜱᴛꜱ", TaskType.ITEM_CRAFT, "CHEST", 10);
        addTask(screen, "BUCKET", "ᴄʀᴀꜰᴛ 4 ʙᴜᴄᴋᴇᴛꜱ", TaskType.ITEM_CRAFT, "BUCKET", 4);
        addTask(screen, "TORCH", "ᴄʀᴀꜰᴛ 28 ᴛᴏʀᴄʜᴇꜱ", TaskType.ITEM_CRAFT, "TORCH", 28);
        addTask(screen, "SHIELD", "ᴄʀᴀꜰᴛ 2 ꜱʜɪᴇʟᴅꜱ", TaskType.ITEM_CRAFT, "SHIELD", 2);
        addTask(screen, "RED_BED", "ᴄʀᴀꜰᴛ 3 ʙᴇᴅꜱ",
            TaskType.ITEM_CRAFT, "WHITE_BED,ORANGE_BED,MAGENTA_BED,LIGHT_BLUE_BED,YELLOW_BED,LIME_BED,PINK_BED,GRAY_BED,LIGHT_GRAY_BED,CYAN_BED,PURPLE_BED,BLUE_BED,BROWN_BED,GREEN_BED,RED_BED,BLACK_BED", 3);
        addTask(screen, "FURNACE", "ꜱᴍᴇʟᴛ 64 ɪʀᴏɴ ɪɴɢᴏᴛꜱ", TaskType.ITEM_SMELT, "IRON_INGOT", 64);
        screenStorage.saveScreen(screen);
        getLogger().info("Created 'crafting' screen.");
    }

    private void createEconomyScreen() {
        if (screenStorage.getScreen("economy") != null) return;
        Screen screen = new Screen("economy",
            "<gradient:#F7971E:#FFD200>ᴇᴄᴏɴᴏᴍʏ");
        screen.setLayout(LayoutType.SINGLE_COLUMN);
        addTask(screen, "GOLD_INGOT", "ᴇᴀʀɴ $1,000", TaskType.MONEY_EARNED, "*", 1000);
        addTask(screen, "EMERALD", "ᴛʀᴀᴅᴇ ᴡɪᴛʜ ᴠɪʟʟᴀɢᴇʀꜱ 40 ᴛɪᴍᴇꜱ", TaskType.VILLAGER_TRADE, "*", 40);
        screenStorage.saveScreen(screen);
        getLogger().info("Created 'economy' screen.");
    }

    private void createRankupScreen() {
        if (screenStorage.getScreen("rankup") != null) return;
        Screen screen = new Screen("rankup",
            "<gradient:#FFF6B7:#F6416C>ʀᴀɴᴋ ᴜᴘ");
        screen.setLayout(LayoutType.SINGLE_COLUMN);

        ScreenElement rankUp = new ScreenElement(ElementType.BUTTON,
            "<gradient:#FFF6B7:#F6416C>ᴘʀᴇꜱꜱ ᴛᴏ ʀᴀɴᴋ ᴜᴘ</gradient>");
        rankUp.setIcon("BEACON");
        rankUp.setAction(new ClickAction(ActionType.RANK_UP, ""));
        screen.getElements().add(rankUp);

        screen.getElements().add(new ScreenElement(ElementType.SEPARATOR, ""));

        addTask(screen, "CLOCK", "ᴘʟᴀʏ ꜰᴏʀ 20 ʜᴏᴜʀꜱ", TaskType.PLAYTIME, "*", 72000);
        addTask(screen, "FURNACE", "ꜱᴍᴇʟᴛ 64 ɪʀᴏɴ ɪɴɢᴏᴛꜱ", TaskType.ITEM_SMELT, "IRON_INGOT", 64);
        addTask(screen, "OAK_BOAT", "ᴛʀᴀᴠᴇʟ 1,000 ʙʟᴏᴄᴋꜱ ʙʏ ʙᴏᴀᴛ", TaskType.DISTANCE_BOAT, "*", 1000);
        addTask(screen, "TOTEM_OF_UNDYING", "ᴅɪᴇ ᴏɴᴄᴇ", TaskType.CUSTOM, "DEATH", 1);

        screenStorage.saveScreen(screen);
        getLogger().info("Created 'rankup' screen.");
    }

    public int getMaxElementsPerPage() { return maxElementsPerPage; }
    public YamlScreenStorage getScreenStorage() { return screenStorage; }
    public SessionManager getSessionManager() { return sessionManager; }
    public PlaceholderManager getPlaceholderManager() { return placeholderManager; }
    public ScreenRenderer getScreenRenderer() { return screenRenderer; }
    public DatabaseManager getDatabase() { return database; }
    public TaskManager getTaskManager() { return taskManager; }
    public RankManager getRankManager() { return rankManager; }
    public VaultHook getVaultHook() { return vaultHook; }
    public Map<UUID, EditorSession> getEditorSessions() { return editorSessions; }
    public Map<String, Function<Player, String>> getDynamicPlaceholders() { return dynamicPlaceholders; }
    public ProgressifyAPI getAPI() { return this; }

    @Override
    public void openScreen(Player player, String screenId) {
        openScreen(player, screenId, 0);
    }

    public void openScreen(Player player, String screenId, int page) {
        Screen screen = screenStorage.getScreen(screenId);
        if (screen == null) {
            player.sendMessage(MM.deserialize("<red>Screen '" + screenId + "' not found."));
            return;
        }
        MenuSession session = sessionManager.getOrCreate(player);
        session.setCurrentScreen(screen);

        int totalElements = screen.getElements().size();
        int totalPages = maxElementsPerPage > 0 ? Math.max(1, (int) Math.ceil((double) totalElements / maxElementsPerPage)) : 1;
        int safePage = Math.max(0, Math.min(page, totalPages - 1));
        session.setCurrentPage(safePage);
        session.setTotalPages(totalPages);

        List<Component> rows = screenRenderer.render(screen, player, true, safePage, totalPages, maxElementsPerPage);
        for (Component row : rows) {
            player.sendMessage(row);
        }
    }

    @Override
    public void registerPlaceholder(String identifier, Function<Player, String> resolver) {
        dynamicPlaceholders.put(identifier, resolver);
    }

    @Override
    public void unregisterPlaceholder(String identifier) {
        dynamicPlaceholders.remove(identifier);
    }

    @Override
    public Screen getScreen(String id) {
        return screenStorage.getScreen(id);
    }

    @Override
    public Screen createScreen(String id, String title) {
        if (screenStorage.getScreen(id) != null) return null;
        Screen screen = new Screen(id, title);
        screenStorage.saveScreen(screen);
        return screen;
    }

    @Override
    public boolean deleteScreen(String id) {
        boolean deleted = screenStorage.deleteScreen(id);
        if (deleted) taskManager.reload();
        return deleted;
    }

    @Override
    public void reloadScreens() {
        screenStorage.reload();
        taskManager.reload();
    }

    @Override
    public void addDynamicButton(String screenId, ScreenElement button) {
        Screen screen = screenStorage.getScreen(screenId);
        if (screen != null) {
            screen.addElement(button);
            screenStorage.saveScreen(screen);
            taskManager.reload();
        }
    }

    @Override
    public long getTaskProgress(Player player, String taskId) {
        return taskManager.getProgress(player, taskId);
    }

    @Override
    public int getTaskTarget(String taskId) {
        return taskManager.getTarget(taskId);
    }

    @Override
    public boolean isTaskCompleted(Player player, String taskId) {
        return taskManager.isCompleted(player, taskId);
    }

    @Override
    public void addTaskProgress(Player player, String taskId, long amount) {
        taskManager.addTaskProgress(player, taskId, amount);
    }

    @Override
    public boolean registerTask(String id, String category, TaskType type, String filter, int target) {
        return taskManager.registerTask(id, category, type, filter, target);
    }

    @Override
    public boolean unregisterTask(String id) {
        return taskManager.unregisterTask(id);
    }

    @Override
    public String getRank(Player player) {
        return rankManager.getRankName(player.getUniqueId());
    }

    @Override
    public String getNextRank(Player player) {
        return rankManager.getNextRankName(player.getUniqueId());
    }

    @Override
    public double getOverallPercent(Player player) {
        return taskManager.getOverallPercent(player);
    }

    @Override
    public int getCompletedCount(Player player) {
        return taskManager.getCompletedCount(player);
    }

    @Override
    public int getTotalTasks() {
        return taskManager.getTotalTasks();
    }

    @Override
    public double getCategoryPercent(Player player, String category) {
        return taskManager.getCategoryPercent(player, category);
    }

    @Override
    public boolean promote(Player player) {
        return rankManager.promote(player) == RankManager.RankResult.SUCCESS;
    }
}
