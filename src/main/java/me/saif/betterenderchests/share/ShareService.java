package me.saif.betterenderchests.share;

import java.security.SecureRandom;
import java.util.*;
import java.util.function.LongSupplier;

/**
 * Keeps the active shares in memory: ids, expiry, the per-player cooldown and the per-player limit.
 * Nothing here touches Bukkit, so it is used from the chat thread as well; every method is synchronized.
 * Shares are not persisted: a restart drops all of them.
 */
public final class ShareService {

    private static final char[] ID_CHARS = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int ID_LENGTH = 10;

    private final LongSupplier clock;
    private final Random random;

    private final Map<String, ShareSnapshot> byId = new HashMap<>();
    private final Map<UUID, Deque<String>> byOwner = new HashMap<>();
    private final Map<UUID, Long> lastShare = new HashMap<>();

    public ShareService(LongSupplier clock) {
        this(clock, new SecureRandom());
    }

    ShareService(LongSupplier clock, Random random) {
        this.clock = clock;
        this.random = random;
    }

    public long now() {
        return clock.getAsLong();
    }

    /**
     * @return milliseconds left before this player may share again, 0 if they may share now
     */
    public synchronized long cooldownLeft(UUID owner, long cooldownMillis) {
        if (cooldownMillis <= 0)
            return 0;
        Long last = lastShare.get(owner);
        if (last == null)
            return 0;
        return Math.max(0, last + cooldownMillis - now());
    }

    /**
     * A random id nobody can guess, unique among the active shares.
     */
    public synchronized String newId() {
        String id;
        do {
            StringBuilder builder = new StringBuilder(ID_LENGTH);
            for (int i = 0; i < ID_LENGTH; i++)
                builder.append(ID_CHARS[random.nextInt(ID_CHARS.length)]);
            id = builder.toString();
        } while (byId.containsKey(id));
        return id;
    }

    /**
     * Stores the share and starts the owner's cooldown. When the owner already has {@code maxActive} shares the oldest
     * ones are dropped, so the limit never blocks sharing.
     */
    public synchronized void register(ShareSnapshot snapshot, int maxActive) {
        purgeExpired();
        byId.put(snapshot.getId(), snapshot);
        Deque<String> owned = byOwner.computeIfAbsent(snapshot.getOwnerId(), uuid -> new ArrayDeque<>());
        owned.addLast(snapshot.getId());
        int limit = Math.max(1, maxActive);
        while (owned.size() > limit)
            byId.remove(owned.removeFirst());
        lastShare.put(snapshot.getOwnerId(), now());
    }

    /**
     * @return the share, or null when there is no such id or it has expired
     */
    public synchronized ShareSnapshot get(String id) {
        ShareSnapshot snapshot = byId.get(id);
        if (snapshot == null)
            return null;
        if (snapshot.isExpired(now())) {
            remove(snapshot);
            return null;
        }
        return snapshot;
    }

    /**
     * Drops every active share of this owner.
     *
     * @return how many were dropped
     */
    public synchronized int revoke(UUID owner) {
        purgeExpired();
        Deque<String> owned = byOwner.remove(owner);
        if (owned == null)
            return 0;
        int count = 0;
        for (String id : owned) {
            if (byId.remove(id) != null)
                count++;
        }
        return count;
    }

    /**
     * Active (not expired) shares, oldest first.
     */
    public synchronized List<ShareSnapshot> active() {
        purgeExpired();
        List<ShareSnapshot> list = new ArrayList<>(byId.values());
        list.sort(Comparator.comparingLong(ShareSnapshot::getCreatedAt));
        return list;
    }

    public synchronized void clear() {
        byId.clear();
        byOwner.clear();
        lastShare.clear();
    }

    private void purgeExpired() {
        long now = now();
        for (ShareSnapshot snapshot : new ArrayList<>(byId.values())) {
            if (snapshot.isExpired(now))
                remove(snapshot);
        }
    }

    private void remove(ShareSnapshot snapshot) {
        byId.remove(snapshot.getId());
        Deque<String> owned = byOwner.get(snapshot.getOwnerId());
        if (owned != null) {
            owned.remove(snapshot.getId());
            if (owned.isEmpty())
                byOwner.remove(snapshot.getOwnerId());
        }
    }
}
