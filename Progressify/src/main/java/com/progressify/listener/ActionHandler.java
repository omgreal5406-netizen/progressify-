package com.progressify.listener;

import com.progressify.ProgressifyPlugin;
import com.progressify.editor.EditorSession;
import com.progressify.menu.MenuSession;
import com.progressify.model.*;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

public class ActionHandler implements Listener {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private final ProgressifyPlugin plugin;

    public ActionHandler(ProgressifyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        String cmd = event.getMessage();
        Player player = event.getPlayer();

        if (cmd.startsWith("/progressify:action ")) {
            event.setCancelled(true);
            String[] parts = cmd.split(" ", 4);
            if (parts.length >= 3) {
                String screenId = parts[1];
                String elementId = parts[2];
                handleAction(player, screenId, elementId);
            }
            return;
        }

        if (cmd.equals("/progressify:back")) {
            event.setCancelled(true);
            handleBack(player);
            return;
        }

        if (cmd.equals("/progressify:close")) {
            event.setCancelled(true);
            handleClose(player);
            return;
        }

        if (cmd.startsWith("/progressify:editor ")) {
            event.setCancelled(true);
            handleEditor(player, cmd);
            return;
        }

        if (cmd.startsWith("/progressify:page ")) {
            event.setCancelled(true);
            String[] parts = cmd.split(" ", 3);
            if (parts.length >= 3) {
                try {
                    int page = Integer.parseInt(parts[2]);
                    plugin.openScreen(player, parts[1], page);
                } catch (NumberFormatException ignored) {}
            }
            return;
        }

        if (cmd.startsWith("/progressify:toggle ")) {
            event.setCancelled(true);
            String[] parts = cmd.split(" ", 3);
            if (parts.length >= 3) {
                handleToggle(player, parts[1], parts[2]);
            }
            return;
        }
    }

    private void handleAction(Player player, String screenId, String elementId) {
        Screen screen = plugin.getScreenStorage().getScreen(screenId);
        if (screen == null) {
            player.sendMessage(MM.deserialize("<red>Screen not found."));
            return;
        }

        ScreenElement element = null;
        for (ScreenElement e : screen.getElements()) {
            if (e.getId().equals(elementId)) {
                element = e;
                break;
            }
        }
        if (element == null) return;

        ClickAction action = element.getAction();
        if (action == null) return;

        switch (action.getType()) {
            case OPEN_SCREEN -> {
                MenuSession session = plugin.getSessionManager().getOrCreate(player);
                session.pushHistory(screenId);
                plugin.getAPI().openScreen(player, action.getValue());
            }
            case GO_BACK -> handleBack(player);
            case CLOSE -> handleClose(player);
            case PLAYER_COMMAND -> player.performCommand(action.getValue());
            case CONSOLE_COMMAND -> plugin.getServer().dispatchCommand(plugin.getServer().getConsoleSender(), action.getValue());
            case SEND_MESSAGE -> player.sendMessage(MM.deserialize(action.getValue() != null ? action.getValue() : ""));
            case PLAY_SOUND -> {
                try {
                    Sound sound = Sound.valueOf(action.getValue().toUpperCase());
                    player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                } catch (IllegalArgumentException e) {
                    player.playSound(player.getLocation(), action.getValue(), 1.0f, 1.0f);
                }
            }
            case RANK_UP -> {
                switch (plugin.getRankManager().promote(player)) {
                    case SUCCESS -> player.sendMessage(MM.deserialize("<green>Ranking up..."));
                    case REQUIREMENTS_NOT_MET -> player.sendMessage(MM.deserialize(
                        "<red>You have not completed all tasks yet! <gray>("
                            + plugin.getTaskManager().getCompletedCount(player) + "<gray>/"
                            + plugin.getTaskManager().getTotalTasks() + "<gray>)"));
                    case ALREADY_MAX -> player.sendMessage(MM.deserialize("<gold>You are already at the highest rank."));
                    case NO_NEXT_RANK -> player.sendMessage(MM.deserialize("<red>No ranks are configured."));
                    case LP_ERROR -> player.sendMessage(MM.deserialize("<red>Rank promotion failed (LuckPerms error)."));
                }
            }
        }
    }

    private void handleBack(Player player) {
        MenuSession session = plugin.getSessionManager().get(player);
        if (session == null) return;
        String prevScreen = session.popHistory();
        if (prevScreen != null) {
            plugin.getAPI().openScreen(player, prevScreen);
        } else {
            handleClose(player);
        }
    }

    private void handleClose(Player player) {
        MenuSession session = plugin.getSessionManager().get(player);
        if (session != null) {
            session.clearHistory();
            session.setCurrentScreen(null);
        }
        player.sendMessage(MM.deserialize("<dark_gray>═══════════════════════════════════"));
        player.sendMessage(MM.deserialize("<dark_gray>Menu closed."));
    }

    private void handleEditor(Player player, String cmd) {
        EditorSession editor = plugin.getEditorSessions().get(player.getUniqueId());
        if (editor == null) return;

        String[] parts = cmd.split(" ");
        if (parts.length < 2) return;

        String action = parts[1];

        if (action.equals("removeindex") && parts.length >= 3) {
            try {
                int index = Integer.parseInt(parts[2]);
                editor.handleRemoveIndex(index);
            } catch (NumberFormatException ignored) {}
            return;
        }

        if (action.equals("moveindex") && parts.length >= 3) {
            try {
                int index = Integer.parseInt(parts[2]);
                editor.handleMoveIndex(index);
            } catch (NumberFormatException ignored) {}
            return;
        }

        if (action.equals("moveto") && parts.length >= 3) {
            try {
                int index = Integer.parseInt(parts[2]);
                editor.handleMoveTo(index);
            } catch (NumberFormatException ignored) {}
            return;
        }

        if (action.equals("setlayout") && parts.length >= 3) {
            editor.handleSetLayout(parts[2]);
            return;
        }

        editor.handleAction(action);
    }

    private void handleToggle(Player player, String screenId, String elementId) {
        Screen screen = plugin.getScreenStorage().getScreen(screenId);
        if (screen == null) return;
        boolean expanding = false;
        for (ScreenElement e : screen.getElements()) {
            if (e.getId().equals(elementId)) {
                expanding = !e.isExpanded();
                e.setExpanded(expanding);
            }
        }
        if (expanding) {
            for (ScreenElement e : screen.getElements()) {
                if (!e.getId().equals(elementId)) {
                    e.setExpanded(false);
                }
            }
        }
        plugin.getScreenStorage().saveScreen(screen);
        plugin.getAPI().openScreen(player, screenId);
    }
}
