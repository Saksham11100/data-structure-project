import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

public class DemandAnalyserTest {
    private DemandAnalyser da;
    private final LocalDate d1 = LocalDate.of(2026, 12, 1);
    private final LocalDate d2 = LocalDate.of(2026, 12, 2);
    private final LocalDate d3 = LocalDate.of(2026, 12, 3);

    @BeforeEach
    void setUp() {
        da = new DemandAnalyser();
        da.recordSale(new SaleRecord("S1", "P001", 10, d1));
        da.recordSale(new SaleRecord("S1", "P001", 12, d2));
        da.recordSale(new SaleRecord("S1", "P001", 11, d3));
        da.recordSale(new SaleRecord("S2", "P001", 20, d1));
        da.recordSale(new SaleRecord("S2", "P001", 22, d2));
        da.recordSale(new SaleRecord("S2", "P001", 60, d3));
        da.recordSale(new SaleRecord("S1", "P002", 5, d1));
    }

    @Test
    void demandByProductAddsUpSales() {
        assertEquals(135, da.demandByProduct().get("P001"));
        assertEquals(5, da.demandByProduct().get("P002"));
    }

    @Test
    void topProductsAreRankedByDemand() {
        assertEquals(List.of("P001"), da.topProducts(1));
        assertEquals(List.of("P001", "P002"), da.topProducts(5));
    }

    @Test
    void lowDemandProductsIncludesProductsWithNoSales() {
        assertEquals(List.of("P002", "P003"),
                da.lowDemandProducts(List.of("P001", "P002", "P003"), 10));
    }

    @Test
    void topStoresAreRankedByDemand() {
        assertEquals(List.of("S2"), da.topStores(1));
    }

    @Test
    void consistentlyHighStoresNeedEveryDayAboveTheMinimum() {
        assertEquals(List.of("S1", "S2"), da.consistentlyHighStores(10));
        assertEquals(List.of("S2"), da.consistentlyHighStores(15));
    }

    @Test
    void spikeIsDetectedWhenLatestDayJumps() {
        // day totals for P001: 30, 34, 71, average of earlier days is 32
        assertTrue(da.hasDemandSpike("P001", 1.5));
        assertFalse(da.hasDemandSpike("P001", 3.0));
    }

    @Test
    void spikeNeedsAtLeastTwoDaysOfHistory() {
        assertFalse(da.hasDemandSpike("P002", 1.5));
    }

    @Test
    void recentUnitsOnlyCountsTheWindow() {
        HashMap<String, HashMap<String, Integer>> recent = da.recentUnits(d3, 2);
        assertEquals(23, (int) recent.get("S1").get("P001"));
        assertEquals(82, (int) recent.get("S2").get("P001"));
        assertNull(recent.get("S1").get("P002"));
    }
}