package com.progressify.listener;

import com.progressify.ProgressifyPlugin;
import com.progressify.editor.EditorSession;
import com.progressify.menu.MenuSession;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public class PlayerListener implements Listener {
    private final ProgressifyPlugin plugin;

    public PlayerListener(ProgressifyPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        plugin.getSessionManager().remove(player);
        plugin.getEditorSessions().remove(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onAsyncPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        EditorSession editor = plugin.getEditorSessions().get(player.getUniqueId());
        if (editor != null && editor.getState() != EditorSession.EditorState.MAIN_MENU) {
            event.setCancelled(true);
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                editor.handleChatInput(event.getMessage());
            });
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onItemHeld(PlayerItemHeldEvent event) {
        if (!plugin.getConfig().getBoolean("settings.scroll-to-navigate", true)) return;
        Player player = event.getPlayer();
        MenuSession session = plugin.getSessionManager().get(player);
        if (session == null || session.getCurrentScreen() == null) return;
        if (session.getTotalPages() <= 1) return;
        if (plugin.getEditorSessions().containsKey(player.getUniqueId())) return;

        int delta = event.getNewSlot() - event.getPreviousSlot();
        if (delta > 4) delta -= 9;
        else if (delta < -4) delta += 9;
        if (delta == 0) return;

        int target = session.getCurrentPage() + (delta > 0 ? 1 : -1);
        if (target < 0 || target >= session.getTotalPages()) return;

        event.setCancelled(true);
        plugin.openScreen(player, session.getCurrentScreen().getId(), target);
    }
}
