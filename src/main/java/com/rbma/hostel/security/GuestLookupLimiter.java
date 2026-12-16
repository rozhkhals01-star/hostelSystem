package com.rbma.hostel.security;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Risk R-08: limits repeated failed booking-ID lookups on the guest portal,
 * so nobody can try many IDs to find other guests' charges.
 */
public class GuestLookupLimiter {

    private final int maxFailures;
    private final long windowMillis;
    private final Map<String, Deque<Long>> failures = new ConcurrentHashMap<>();

    public GuestLookupLimiter(int maxFailures, int windowMinutes) {
        this.maxFailures = maxFailures;
        this.windowMillis = windowMinutes * 60_000L;
    }

    public boolean isBlocked(String client) {
        Deque<Long> times = failures.get(client);
        if (times == null) {
            return false;
        }
        synchronized (times) {
            prune(times);
            return times.size() >= maxFailures;
        }
    }

    public void recordFailure(String client) {
        Deque<Long> times = failures.computeIfAbsent(client, k -> new ArrayDeque<>());
        synchronized (times) {
            prune(times);
            times.addLast(System.currentTimeMillis());
        }
    }

    private void prune(Deque<Long> times) {
        long limit = System.currentTimeMillis() - windowMillis;
        while (!times.isEmpty() && times.peekFirst() < limit) {
            times.removeFirst();
        }
    }
}
