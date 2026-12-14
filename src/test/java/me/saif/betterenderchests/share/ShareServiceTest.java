package me.saif.betterenderchests.share;

import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class ShareServiceTest {

    private final AtomicLong clock = new AtomicLong(1_000_000);
    private final ShareService service = new ShareService(clock::get);
    private final UUID owner = UUID.randomUUID();

    private ShareSnapshot share(UUID owner, long ttl, UUID onlyViewer) {
        long now = clock.get();
        return new ShareSnapshot(service.newId(), owner, "Owner", 3, new ItemStack[27], now, now + ttl, onlyViewer);
    }

    @Test
    void registeredShareCanBeFoundUntilItExpires() {
        ShareSnapshot snapshot = share(owner, 10_000, null);
        service.register(snapshot, 3);

        assertSame(snapshot, service.get(snapshot.getId()));
        clock.addAndGet(9_999);
        assertSame(snapshot, service.get(snapshot.getId()));
        clock.addAndGet(1);
        assertNull(service.get(snapshot.getId()), "expired shares must not open");
        assertTrue(service.active().isEmpty());
    }

    @Test
    void unknownIdIsNull() {
        assertNull(service.get("doesNotExist"));
    }

    @Test
    void cooldownStartsWithEachShare() {
        assertEquals(0, service.cooldownLeft(owner, 30_000));
        service.register(share(owner, 600_000, null), 3);

        assertEquals(30_000, service.cooldownLeft(owner, 30_000));
        clock.addAndGet(12_000);
        assertEquals(18_000, service.cooldownLeft(owner, 30_000));
        clock.addAndGet(18_000);
        assertEquals(0, service.cooldownLeft(owner, 30_000));
    }

    @Test
    void zeroCooldownNeverBlocks() {
        service.register(share(owner, 600_000, null), 3);
        assertEquals(0, service.cooldownLeft(owner, 0));
    }

    @Test
    void cooldownIsPerPlayer() {
        service.register(share(owner, 600_000, null), 3);
        assertEquals(0, service.cooldownLeft(UUID.randomUUID(), 30_000));
    }

    @Test
    void limitDropsTheOldestShare() {
        ShareSnapshot first = share(owner, 600_000, null);
        service.register(first, 2);
        clock.addAndGet(1);
        ShareSnapshot second = share(owner, 600_000, null);
        service.register(second, 2);
        clock.addAndGet(1);
        ShareSnapshot third = share(owner, 600_000, null);
        service.register(third, 2);

        assertNull(service.get(first.getId()));
        assertSame(second, service.get(second.getId()));
        assertSame(third, service.get(third.getId()));
    }

    @Test
    void revokeRemovesOnlyThatOwnersShares() {
        UUID other = UUID.randomUUID();
        ShareSnapshot mine = share(owner, 600_000, null);
        ShareSnapshot theirs = share(other, 600_000, null);
        service.register(mine, 3);
        service.register(theirs, 3);

        assertEquals(1, service.revoke(owner));
        assertNull(service.get(mine.getId()));
        assertSame(theirs, service.get(theirs.getId()));
        assertEquals(0, service.revoke(owner));
    }

    @Test
    void idsAreUniqueAndLongEnoughToNotBeGuessed() {
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 2_000; i++) {
            String id = service.newId();
            assertEquals(10, id.length());
            assertTrue(id.matches("[A-Za-z0-9]+"), id);
            ids.add(id);
        }
        assertEquals(2_000, ids.size());
    }

    @Test
    void privateShareOnlyOpensForTargetOwnerAndAdmin() {
        UUID target = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        ShareSnapshot snapshot = share(owner, 600_000, target);

        assertTrue(snapshot.isPrivate());
        assertTrue(snapshot.canView(target, false));
        assertTrue(snapshot.canView(owner, false));
        assertFalse(snapshot.canView(stranger, false));
        assertTrue(snapshot.canView(stranger, true));
    }

    @Test
    void publicShareOpensForEverybody() {
        assertTrue(share(owner, 600_000, null).canView(UUID.randomUUID(), false));
    }

    @Test
    void ownerIsNotifiedOncePerViewer() {
        ShareSnapshot snapshot = share(owner, 600_000, null);
        UUID viewer = UUID.randomUUID();
        assertTrue(snapshot.markNotified(viewer));
        assertFalse(snapshot.markNotified(viewer));
        assertTrue(snapshot.markNotified(UUID.randomUUID()));
    }
}
