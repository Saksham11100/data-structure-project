import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

public class AllocationStrategyTest {
    private ArrayList<ReplenishmentRequest> requests;

    private ReplenishmentRequest request(String id, int quantity, int stock,
                                         int priority, int demand, int days) {
        Store s = new Store(id, "Store " + id);
        s.addStock("P001", stock);
        return new ReplenishmentRequest(s, "P001", quantity, stock, priority, demand,
                LocalDate.now().plusDays(days));
    }

    @BeforeEach
    void setUp() {
        requests = new ArrayList<>();
        requests.add(request("S1", 200, 0, 1, 150, 1));
        requests.add(request("S2", 150, 15, 2, 120, 3));
        requests.add(request("S3", 150, 30, 2, 100, 5));
        requests.add(request("S4", 150, 50, 3, 60, 7));
        requests.add(request("S5", 100, 60, 3, 40, 10));
    }

    @Test
    void greedyServesMostUrgentRequestsFirst() {
        assertArrayEquals(new int[]{200, 150, 150, 0, 0},
                new GreedyPriorityStrategy().allocate(requests, 500));
    }

    @Test
    void proportionalSharesStockByRequestSize() {
        assertArrayEquals(new int[]{134, 100, 100, 100, 66},
                new ProportionalStrategy().allocate(requests, 500));
    }

    @Test
    void proportionalFillsEverythingWhenThereIsEnoughStock() {
        assertArrayEquals(new int[]{200, 150, 150, 150, 100},
                new ProportionalStrategy().allocate(requests, 1000));
    }

    @Test
    void weightedScoreFavoursUrgentStoreButStillSharesStock() {
        int[] amounts = new WeightedScoreStrategy().allocate(requests, 500);
        int total = 0;
        for (int a : amounts) {
            total += a;
        }
        assertEquals(500, total);
        assertEquals(200, amounts[0]);
        assertTrue(amounts[3] > 0);
        assertTrue(amounts[4] > 0);
    }

    @Test
    void noStrategyGivesMoreThanAvailableOrMoreThanRequested() {
        AllocationStrategy[] strategies = {
                new GreedyPriorityStrategy(), new ProportionalStrategy(), new WeightedScoreStrategy()};
        for (AllocationStrategy s : strategies) {
            int[] amounts = s.allocate(requests, 300);
            int total = 0;
            for (int i = 0; i < amounts.length; i++) {
                assertTrue(amounts[i] <= requests.get(i).getQuantityRemaining());
                total += amounts[i];
            }
            assertTrue(total <= 300);
        }
    }

    @Test
    void noStockMeansNothingIsAllocated() {
        AllocationStrategy[] strategies = {
                new GreedyPriorityStrategy(), new ProportionalStrategy(), new WeightedScoreStrategy()};
        for (AllocationStrategy s : strategies) {
            for (int a : s.allocate(requests, 0)) {
                assertEquals(0, a);
            }
        }
    }

    @Test
    void allocateBatchUpdatesCentreAndKeepsShortfallsAsUnfulfilled() {
        InventoryManager im = new InventoryManager();
        DistributionCentre dc = new DistributionCentre("DC1", "London DC");
        dc.addStock("P001", 500);
        im.addCentre(dc);
        for (ReplenishmentRequest r : requests) {
            im.addStore(r.getStore());
            im.getRequestManager().addRequest(r);
        }

        ArrayList<AllocationResult> results = im.allocateBatch("P001", new ProportionalStrategy());

        assertEquals(5, results.size());
        assertEquals(0, dc.getStock("P001"));
        assertEquals(0, im.getRequestManager().size());
        assertEquals(5, im.getUnfulfilled().size());
    }

    @Test
    void allocateBatchCanDrawFromSeveralCentres() {
        InventoryManager im = new InventoryManager();
        DistributionCentre a = new DistributionCentre("DC1", "Centre A");
        DistributionCentre b = new DistributionCentre("DC2", "Centre B");
        a.addStock("P001", 100);
        b.addStock("P001", 100);
        im.addCentre(a);
        im.addCentre(b);
        im.getRequestManager().addRequest(requests.get(1));

        ArrayList<AllocationResult> results = im.allocateBatch("P001", new GreedyPriorityStrategy());

        assertEquals(150, results.get(0).getQuantityAllocated());
        assertEquals("several centres", results.get(0).getCentreName());
        assertEquals(50, a.getStock("P001") + b.getStock("P001"));
    }

    @Test
    void reservedStrategyProtectsUrgentRequestsButStillSharesTheRest() {
        int[] amounts = new ReservedStockStrategy().allocate(requests, 250);
        assertTrue(amounts[0] >= 150);
        assertTrue(amounts[3] > 0);
        assertTrue(amounts[4] > 0);
        assertEquals(250, StrategyEvaluator.total(amounts));
    }

    @Test
    void reservedStrategyWithNoReserveMatchesWeightedScore() {
        assertArrayEquals(new WeightedScoreStrategy().allocate(requests, 250),
                new ReservedStockStrategy(0.0, new HashMap<>()).allocate(requests, 250));
    }

    @Test
    void unusedReserveGoesBackToTheOtherRequests() {
        ArrayList<ReplenishmentRequest> noUrgent = new ArrayList<>(requests.subList(1, 5));
        int[] amounts = new ReservedStockStrategy().allocate(noUrgent, 300);
        assertEquals(300, StrategyEvaluator.total(amounts));
    }

    @Test
    void reservedStrategyFillsEveryoneWhenThereIsEnoughStock() {
        assertArrayEquals(new int[]{200, 150, 150, 150, 100},
                new ReservedStockStrategy().allocate(requests, 1000));
    }

    @Test
    void reservedStrategyNeverExceedsStockOrRequests() {
        ReservedStockStrategy s = new ReservedStockStrategy();
        for (int available : new int[]{0, 1, 100, 300, 750, 2000}) {
            int[] amounts = s.allocate(requests, available);
            int total = 0;
            for (int i = 0; i < amounts.length; i++) {
                assertTrue(amounts[i] >= 0);
                assertTrue(amounts[i] <= requests.get(i).getQuantityRemaining());
                total += amounts[i];
            }
            assertTrue(total <= available);
        }
    }

    @Test
    void weightedScoreUsesTheDateItIsGiven() {
        ArrayList<ReplenishmentRequest> pair = new ArrayList<>();
        pair.add(request("A", 100, 10, 2, 50, 1));
        pair.add(request("B", 100, 10, 2, 50, 10));

        WeightedScoreStrategy s = new WeightedScoreStrategy();
        double[] now = s.scores(pair);
        assertTrue(now[0] > now[1]);

        s.setToday(LocalDate.now().plusDays(60));
        double[] later = s.scores(pair);
        assertEquals(later[0], later[1], 0.0001);
    }
}