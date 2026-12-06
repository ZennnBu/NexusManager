package dev.zennbu.nexuscontrol.data;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

/** In-memory activity log. It intentionally clears on every server restart. */
public final class ActivityLog {
    private static final int MAX_ENTRIES = 1000;
    private final Deque<Entry> entries = new ArrayDeque<>();

    public synchronized void add(String actor, String action, String detail) {
        entries.addFirst(new Entry(actor, action, detail, Instant.now()));
        while (entries.size() > MAX_ENTRIES) entries.removeLast();
    }

    public synchronized Entry[] snapshot() {
        return entries.toArray(Entry[]::new);
    }

    public record Entry(String actor, String action, String detail, Instant timestamp) { }
}
