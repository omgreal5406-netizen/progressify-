package com.progressify.menu;

import com.progressify.model.Screen;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;

public class MenuSession {
    private final Player player;
    private Screen currentScreen;
    private final Deque<String> history;
    private int currentPage;
    private int totalPages;

    public MenuSession(Player player) {
        this.player = player;
        this.history = new ArrayDeque<>();
        this.currentPage = 0;
        this.totalPages = 1;
    }

    public Player getPlayer() { return player; }
    public Screen getCurrentScreen() { return currentScreen; }
    public void setCurrentScreen(Screen screen) { this.currentScreen = screen; }
    public int getCurrentPage() { return currentPage; }
    public void setCurrentPage(int page) { this.currentPage = page; }
    public int getTotalPages() { return totalPages; }
    public void setTotalPages(int totalPages) { this.totalPages = totalPages; }

    public void pushHistory(String screenId) {
        if (currentScreen != null) {
            history.push(currentScreen.getId());
        }
    }

    public String popHistory() {
        return history.isEmpty() ? null : history.pop();
    }

    public boolean hasHistory() {
        return !history.isEmpty();
    }

    public void clearHistory() {
        history.clear();
    }
}
