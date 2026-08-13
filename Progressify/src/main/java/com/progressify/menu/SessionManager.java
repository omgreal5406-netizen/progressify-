package com.progressify.menu;

import org.bukkit.entity.Player;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class SessionManager {
    private final Map<UUID, MenuSession> sessions = new ConcurrentHashMap<>();

    public MenuSession getOrCreate(Player player) {
        return sessions.computeIfAbsent(player.getUniqueId(), k -> new MenuSession(player));
    }

    public MenuSession get(Player player) {
        return sessions.get(player.getUniqueId());
    }

    public void remove(Player player) {
        sessions.remove(player.getUniqueId());
    }

    public boolean hasSession(Player player) {
        return sessions.containsKey(player.getUniqueId());
    }
}
