package com.progressify.task;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

public class PlayerProgress {
    private final UUID uuid;
    private final ConcurrentMap<String, AtomicLong> progress = new ConcurrentHashMap<>();
    private volatile boolean dirty;
    private long playtimeStart;
    private double lastBalance;

    public PlayerProgress(UUID uuid) {
        this.uuid = uuid;
        this.playtimeStart = System.currentTimeMillis();
    }

    public UUID getUuid() { return uuid; }

    public long get(String taskId) {
        AtomicLong value = progress.get(taskId);
        return value == null ? 0L : value.get();
    }

    public void add(String taskId, long amount, long cap) {
        progress.compute(taskId, (k, current) -> {
            long next = (current == null ? 0L : current.get()) + amount;
            if (cap > 0 && next > cap) next = cap;
            return new AtomicLong(next);
        });
        dirty = true;
    }

    public void set(String taskId, long value) {
        progress.compute(taskId, (k, current) -> new AtomicLong(value));
        dirty = true;
    }

    public ConcurrentMap<String, AtomicLong> getProgress() { return progress; }

    public boolean isDirty() { return dirty; }
    public void setDirty(boolean dirty) { this.dirty = dirty; }

    public long getPlaytimeStart() { return playtimeStart; }
    public void resetPlaytimeStart() { this.playtimeStart = System.currentTimeMillis(); }

    public double getLastBalance() { return lastBalance; }
    public void setLastBalance(double lastBalance) { this.lastBalance = lastBalance; }
}
