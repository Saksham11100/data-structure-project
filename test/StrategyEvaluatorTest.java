import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

public class StrategyEvaluatorTest {

    private ReplenishmentRequest request(String id, int quantity, int priority) {
        Store s = new Store(id, "Store " + id);
        return new ReplenishmentRequest(s, "P001", quantity, 0, priority, 50,
                LocalDate.now().plusDays(3));
    }

    @Test
    void jainIndexIsOneWhenEveryoneGetsTheSameShare() {
        ArrayList<ReplenishmentRequest> list = new ArrayList<>();
        list.add(request("A", 100, 1));
        list.add(request("B", 100, 2));
        list.add(request("C", 100, 3));
        assertEquals(1.0, StrategyEvaluator.jainIndex(list, new int[]{50, 50, 50}), 0.0001);
    }

    @Test
    void jainIndexDropsWhenOneStoreGetsEverything() {
        ArrayList<ReplenishmentRequest> list = new ArrayList<>();
        list.add(request("A", 100, 1));
        list.add(request("B", 100, 2));
        list.add(request("C", 100, 3));
        assertEquals(1.0 / 3, StrategyEvaluator.jainIndex(list, new int[]{100, 0, 0}), 0.0001);
    }

    @Test
    void urgentFillCountsOnlyPriorityOneRequests() {
        ArrayList<ReplenishmentRequest> list = new ArrayList<>();
        list.add(request("A", 200, 1));
        list.add(request("B", 100, 3));
        int[] amounts = {100, 100};
        assertEquals(0.5, StrategyEvaluator.urgentFill(list, amounts), 0.0001);
        assertEquals(1, StrategyEvaluator.fullyMet(list, amounts));
        assertEquals(0.5, StrategyEvaluator.lowestFill(list, amounts), 0.0001);
        assertEquals(200, StrategyEvaluator.total(amounts));
    }
}