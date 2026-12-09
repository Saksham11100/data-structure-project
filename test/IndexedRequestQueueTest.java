import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

public class IndexedRequestQueueTest {
    private final Store store = new Store("S1", "Test Store");

    private ReplenishmentRequest req(int priority, int days) {
        return new ReplenishmentRequest(store, "P001", 10, 0, priority, 10,
                LocalDate.now().plusDays(days));
    }

    private IndexedRequestQueue newQueue() {
        return new IndexedRequestQueue(RequestManager.ORDER);
    }

    private void assertPollsInOrder(IndexedRequestQueue q, int expectedCount) {
        ReplenishmentRequest previous = null;
        int count = 0;
        while (!q.isEmpty()) {
            ReplenishmentRequest current = q.poll();
            if (previous != null) {
                assertTrue(RequestManager.ORDER.compare(previous, current) <= 0);
            }
            previous = current;
            count++;
        }
        assertEquals(expectedCount, count);
    }

    @Test
    void pollsInPriorityThenDeadlineOrder() {
        IndexedRequestQueue q = newQueue();
        ReplenishmentRequest low = req(3, 1);
        ReplenishmentRequest urgentLate = req(1, 9);
        ReplenishmentRequest urgentSoon = req(1, 2);
        q.add(low);
        q.add(urgentLate);
        q.add(urgentSoon);

        assertSame(urgentSoon, q.poll());
        assertSame(urgentLate, q.poll());
        assertSame(low, q.poll());
        assertNull(q.poll());
    }

    @Test
    void removingFromTheMiddleKeepsTheOrder() {
        IndexedRequestQueue q = newQueue();
        ArrayList<ReplenishmentRequest> all = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            ReplenishmentRequest r = req(1 + i % 3, i);
            all.add(r);
            q.add(r);
        }
        int id = all.get(7).getId();

        assertTrue(q.remove(id));
        assertFalse(q.contains(id));
        assertFalse(q.remove(id));
        assertEquals(19, q.size());
        assertPollsInOrder(q, 19);
    }

    @Test
    void removingTopLastAndUnknownRequests() {
        IndexedRequestQueue q = newQueue();
        ReplenishmentRequest top = req(1, 1);
        ReplenishmentRequest middle = req(2, 5);
        ReplenishmentRequest last = req(3, 9);
        q.add(middle);
        q.add(last);
        q.add(top);

        assertTrue(q.remove(top.getId()));
        assertSame(middle, q.peek());
        assertTrue(q.remove(last.getId()));
        assertEquals(1, q.size());
        assertFalse(q.remove(99999));
        assertSame(middle, q.poll());
        assertTrue(q.isEmpty());
    }

    @Test
    void randomAddsAndCancelsStayConsistent() {
        Random rnd = new Random(7);
        IndexedRequestQueue q = newQueue();
        ArrayList<ReplenishmentRequest> live = new ArrayList<>();
        for (int i = 0; i < 500; i++) {
            ReplenishmentRequest r = req(1 + rnd.nextInt(3), rnd.nextInt(30));
            q.add(r);
            live.add(r);
        }
        for (int i = 0; i < 150; i++) {
            ReplenishmentRequest victim = live.remove(rnd.nextInt(live.size()));
            assertTrue(q.remove(victim.getId()));
        }
        assertEquals(350, q.size());
        assertPollsInOrder(q, 350);
    }

    @Test
    void updateMovesARequestWhenItsPriorityChanges() {
        IndexedRequestQueue q = newQueue();
        ReplenishmentRequest a = req(1, 1);
        ReplenishmentRequest b = req(2, 2);
        ReplenishmentRequest c = req(3, 3);
        q.add(a);
        q.add(b);
        q.add(c);

        c.setPriority(1);
        assertTrue(q.update(c.getId()));

        assertSame(a, q.poll());
        assertSame(c, q.poll());
        assertSame(b, q.poll());
        assertFalse(q.update(99999));
    }

    @Test
    void randomPriorityChangesKeepTheQueueOrdered() {
        Random rnd = new Random(11);
        IndexedRequestQueue q = newQueue();
        ArrayList<ReplenishmentRequest> all = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            ReplenishmentRequest r = req(1 + rnd.nextInt(3), rnd.nextInt(30));
            all.add(r);
            q.add(r);
        }
        for (int i = 0; i < 200; i++) {
            ReplenishmentRequest r = all.get(rnd.nextInt(all.size()));
            r.setPriority(1 + rnd.nextInt(3));
            assertTrue(q.update(r.getId()));
        }
        assertPollsInOrder(q, 300);
    }

    @Test
    void equalRequestsComeOutInCreationOrder() {
        IndexedRequestQueue q = newQueue();
        for (int i = 0; i < 200; i++) {
            q.add(req(2, 5));
        }
        int previousId = -1;
        while (!q.isEmpty()) {
            int id = q.poll().getId();
            assertTrue(id > previousId);
            previousId = id;
        }
    }
}