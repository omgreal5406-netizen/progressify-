package com.progressify.command;

import com.progressify.ProgressifyPlugin;
import com.progressify.editor.EditorSession;
import com.progressify.model.Screen;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class ProgressifyCommand implements TabExecutor {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final ProgressifyPlugin plugin;

    public ProgressifyCommand(ProgressifyPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sender.sendMessage(MM.deserialize("<gold>Progressify <gray>v1.0.0"));
            sender.sendMessage(MM.deserialize("<gray>/progressify <yellow>create</yellow> <name> <gradient:#FFE066:#FB8500>(optional gradient title)</gradient>"));
            sender.sendMessage(MM.deserialize("<gray>/progressify <yellow>edit</yellow> <name>"));
            sender.sendMessage(MM.deserialize("<gray>/progressify <yellow>delete</yellow> <name>"));
            sender.sendMessage(MM.deserialize("<gray>/progressify <yellow>open</yellow> <name>"));
            sender.sendMessage(MM.deserialize("<gray>/progressify <yellow>duplicate</yellow> <name> <newname>"));
            sender.sendMessage(MM.deserialize("<gray>/progressify <yellow>add</yellow> <name> <button|text|progressbar|category|task>"));
            sender.sendMessage(MM.deserialize("<gray>/progressify <yellow>rankup</yellow>"));
            sender.sendMessage(MM.deserialize("<gray>/progressify <yellow>list</yellow>"));
            sender.sendMessage(MM.deserialize("<gray>/progressify <yellow>reload</yellow>"));
            return true;
        }

        String sub = args[0].toLowerCase();

        switch (sub) {
            case "create" -> handleCreate(sender, args);
            case "edit" -> handleEdit(sender, args);
            case "delete" -> handleDelete(sender, args);
            case "open" -> handleOpen(sender, args);
            case "duplicate" -> handleDuplicate(sender, args);
            case "add" -> handleAdd(sender, args);
            case "rankup" -> handleRankUp(sender);
            case "list" -> handleList(sender);
            case "reload" -> handleReload(sender);
            default -> sender.sendMessage(MM.deserialize("<red>Unknown subcommand: " + sub));
        }
        return true;
    }

    private void handleCreate(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(MM.deserialize("<red>Usage: /progressify create <name> [title]"));
            return;
        }
        String name = args[1].toLowerCase();
        if (plugin.getScreenStorage().getScreen(name) != null) {
            sender.sendMessage(MM.deserialize("<red>Screen '" + name + "' already exists."));
            return;
        }

        String title;
        if (args.length >= 3) {
            StringBuilder sb = new StringBuilder();
            for (int i = 2; i < args.length; i++) {
                if (i > 2) sb.append(" ");
                sb.append(args[i]);
            }
            title = sb.toString();
        } else {
            String displayName = name.substring(0, 1).toUpperCase() + (name.length() > 1 ? name.substring(1) : "");
            title = "<gradient:#FFE066:#FB8500>" + displayName + "</gradient>";
        }

        Screen screen = new Screen(name, title);
        plugin.getScreenStorage().saveScreen(screen);
        sender.sendMessage(MM.deserialize("<green>Screen '<gold>" + name + "<green>' created."));
        sender.sendMessage(MM.deserialize("<gray>Use <white>/progressify edit " + name + " <gray>to add elements."));
    }

    private void handleEdit(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MM.deserialize("<red>Only players can edit screens."));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(MM.deserialize("<red>Usage: /progressify edit <name>"));
            return;
        }
        String name = args[1].toLowerCase();
        Screen screen = plugin.getScreenStorage().getScreen(name);
        if (screen == null) {
            sender.sendMessage(MM.deserialize("<red>Screen '" + name + "' not found."));
            return;
        }
        EditorSession editor = new EditorSession(plugin, player, screen);
        plugin.getEditorSessions().put(player.getUniqueId(), editor);
        editor.showEditor();
    }

    private void handleDelete(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(MM.deserialize("<red>Usage: /progressify delete <name>"));
            return;
        }
        String name = args[1].toLowerCase();
        if (plugin.getScreenStorage().deleteScreen(name)) {
            sender.sendMessage(MM.deserialize("<green>Screen '<gold>" + name + "<green>' deleted."));
        } else {
            sender.sendMessage(MM.deserialize("<red>Screen '" + name + "' not found."));
        }
    }

    private void handleOpen(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MM.deserialize("<red>Only players can open screens."));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(MM.deserialize("<red>Usage: /progressify open <name>"));
            return;
        }
        String name = args[1].toLowerCase();
        Screen screen = plugin.getScreenStorage().getScreen(name);
        if (screen == null) {
            sender.sendMessage(MM.deserialize("<red>Screen '" + name + "' not found."));
            return;
        }
        plugin.getAPI().openScreen(player, name);
    }

    private void handleList(CommandSender sender) {
        List<Screen> screens = plugin.getScreenStorage().getAllScreens();
        if (screens.isEmpty()) {
            sender.sendMessage(MM.deserialize("<gray>No screens created yet."));
            return;
        }
        sender.sendMessage(MM.deserialize("<gold>Progressify Screens:"));
        for (Screen screen : screens) {
            sender.sendMessage(MM.deserialize("<gray> - <white>" + screen.getId()
                + " <dark_gray>(<gray>" + screen.getElements().size() + " elements<dark_gray>)"));
        }
    }

    private void handleReload(CommandSender sender) {
        plugin.reloadScreens();
        sender.sendMessage(MM.deserialize("<green>All screens and tasks reloaded."));
    }

    private void handleDuplicate(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(MM.deserialize("<red>Usage: /progressify duplicate <name> <newname>"));
            return;
        }
        String name = args[1].toLowerCase();
        String newName = args[2].toLowerCase();
        Screen source = plugin.getScreenStorage().getScreen(name);
        if (source == null) {
            sender.sendMessage(MM.deserialize("<red>Screen '" + name + "' not found."));
            return;
        }
        if (plugin.getScreenStorage().getScreen(newName) != null) {
            sender.sendMessage(MM.deserialize("<red>Screen '" + newName + "' already exists."));
            return;
        }
        Screen copy = new Screen(newName, source.getTitle());
        copy.setLayout(source.getLayout());
        copy.setColumns(source.getColumns());
        for (com.progressify.model.ScreenElement element : source.getElements()) {
            copy.getElements().add(deepCopyElement(element));
        }
        plugin.getScreenStorage().saveScreen(copy);
        plugin.getTaskManager().reload();
        sender.sendMessage(MM.deserialize("<green>Screen '<gold>" + name + "<green>' duplicated as '<gold>" + newName + "<green>'."));
    }

    private com.progressify.model.ScreenElement deepCopyElement(com.progressify.model.ScreenElement source) {
        com.progressify.model.ScreenElement copy = new com.progressify.model.ScreenElement();
        copy.setType(source.getType());
        copy.setText(source.getText());
        copy.setIcon(source.getIcon());
        copy.setPlaceholder(source.getPlaceholder());
        copy.setFilledChar(source.getFilledChar());
        copy.setEmptyChar(source.getEmptyChar());
        copy.setBarLength(source.getBarLength());
        copy.setShowPercentage(source.isShowPercentage());
        copy.setTaskType(source.getTaskType());
        copy.setTaskFilter(source.getTaskFilter());
        copy.setTaskTarget(source.getTaskTarget());
        if (source.getAction() != null) {
            copy.setAction(new com.progressify.model.ClickAction(source.getAction().getType(), source.getAction().getValue()));
        }
        for (com.progressify.model.ScreenElement child : source.getChildren()) {
            copy.getChildren().add(deepCopyElement(child));
        }
        return copy;
    }

    private void handleAdd(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MM.deserialize("<red>Only players can add elements."));
            return;
        }
        if (args.length < 2) {
            sender.sendMessage(MM.deserialize("<red>Usage: /progressify add <name> <button|text|progressbar|category|task>"));
            return;
        }
        String name = args[1].toLowerCase();
        Screen screen = plugin.getScreenStorage().getScreen(name);
        if (screen == null) {
            sender.sendMessage(MM.deserialize("<red>Screen '" + name + "' not found."));
            return;
        }
        EditorSession editor = plugin.getEditorSessions().get(player.getUniqueId());
        if (editor == null || editor.getScreen() != screen) {
            editor = new EditorSession(plugin, player, screen);
            plugin.getEditorSessions().put(player.getUniqueId(), editor);
        }
        if (args.length < 3) {
            editor.showEditor();
            return;
        }
        String element = args[2].toLowerCase();
        switch (element) {
            case "button" -> editor.handleAction("addbutton");
            case "text" -> editor.handleAction("addtext");
            case "progressbar" -> editor.handleAction("addprogress");
            case "category" -> editor.handleAction("addcategory");
            case "task" -> editor.handleAction("addtask");
            default -> sender.sendMessage(MM.deserialize("<red>Unknown element type. Use button, text, progressbar, category or task."));
        }
    }

    private void handleRankUp(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(MM.deserialize("<red>Only players can rank up."));
            return;
        }
        switch (plugin.getRankManager().promote(player)) {
            case SUCCESS -> player.sendMessage(MM.deserialize("<green>Ranking up..."));
            case REQUIREMENTS_NOT_MET -> player.sendMessage(MM.deserialize("<red>You have not completed all tasks yet."));
            case ALREADY_MAX -> player.sendMessage(MM.deserialize("<gold>You are already at the highest rank."));
            case NO_NEXT_RANK -> player.sendMessage(MM.deserialize("<red>No ranks are configured."));
            case LP_ERROR -> player.sendMessage(MM.deserialize("<red>Rank promotion failed (LuckPerms error)."));
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String alias, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            completions.addAll(List.of("create", "edit", "delete", "open", "duplicate", "add", "rankup", "list", "reload"));
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase();
            if (List.of("edit", "delete", "open", "duplicate", "add").contains(sub)) {
                completions.addAll(plugin.getScreenStorage().getAllScreens().stream()
                    .map(Screen::getId).collect(Collectors.toList()));
            }
        } else if (args.length == 3) {
            String sub = args[0].toLowerCase();
            if (sub.equals("add")) {
                completions.addAll(List.of("button", "text", "progressbar", "category", "task"));
            }
        }
        return completions.stream().filter(s -> s.startsWith(args[args.length - 1].toLowerCase())).collect(Collectors.toList());
    }
}
