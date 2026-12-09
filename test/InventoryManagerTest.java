import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class InventoryManagerTest {
    private InventoryManager im;
    private DistributionCentre dc;
    private Store hounslow;
    private Store kingston;
    private LocalDate deadline = LocalDate.now().plusDays(2);

    @BeforeEach
    void setUp() {
        im = new InventoryManager();
        im.addProduct(new Product("P001", "Milk 2L", "Dairy", "FarmHome"));
        im.addProduct(new Product("P002", "Bread", "Bakery", "BakeHeaven"));

        dc = new DistributionCentre("DC1", "London DC");
        im.addCentre(dc);

        hounslow = new Store("S1", "Hounslow Store");
        hounslow.addStock("P001", 5);
        hounslow.setMinLevel("P001", 20);
        im.addStore(hounslow);

        kingston = new Store("S2", "Kingston Store");
        kingston.setMinLevel("P001", 30);
        im.addStore(kingston);
    }

    @Test
    void findProductReturnsNullForUnknownCode() {
        assertNotNull(im.findProduct("P001"));
        assertNull(im.findProduct("P999"));
    }

    @Test
    void findByCategoryReturnsOnlyMatchingProducts() {
        assertEquals(1, im.findByCategory("Dairy").size());
        assertEquals(0, im.findByCategory("Frozen").size());
    }

    @Test
    void noRequestCreatedWhenStoreIsAboveMinimum() {
        hounslow.addStock("P001", 100);
        assertNull(im.checkAndRequest("S1", "P001", 40, deadline));
        assertEquals(0, im.getRequestManager().size());
    }

    @Test
    void urgentRequestIsProcessedFirst() {
        im.checkAndRequest("S1", "P001", 40, deadline);
        im.checkAndRequest("S2", "P001", 60, deadline);
        assertEquals("Kingston Store", im.getRequestManager().peekNext().getStore().getName());
    }

    @Test
    void allocationWithEnoughStockFulfilsBothRequests() {
        dc.addStock("P001", 500);
        im.checkAndRequest("S1", "P001", 40, deadline);
        im.checkAndRequest("S2", "P001", 60, deadline);

        im.processNextRequest();
        im.processNextRequest();

        assertEquals(405, dc.getStock("P001"));
        assertEquals(60, kingston.getStock("P001"));
        assertEquals(40, hounslow.getStock("P001"));
        assertEquals(0, im.getUnfulfilled().size());
    }

    @Test
    void shortfallLeavesRequestPartlyFulfilled() {
        dc.addStock("P001", 80);
        im.checkAndRequest("S1", "P001", 40, deadline);
        im.checkAndRequest("S2", "P001", 60, deadline);

        im.processNextRequest();
        AllocationResult second = im.processNextRequest();

        assertEquals(20, second.getQuantityAllocated());
        assertEquals(15, second.getRequest().getQuantityRemaining());
        assertEquals(0, dc.getStock("P001"));
        assertEquals(1, im.getUnfulfilled().size());
    }

    @Test
    void requestWithNoStockAnywhereIsKeptAsUnfulfilled() {
        im.checkAndRequest("S2", "P001", 60, deadline);
        AllocationResult result = im.processNextRequest();

        assertEquals(0, result.getQuantityAllocated());
        assertEquals(1, im.getUnfulfilled().size());
    }

    @Test
    void processingEmptyQueueReturnsNull() {
        assertNull(im.processNextRequest());
    }

    @Test
    void removeStockFailsWhenNotEnoughStock() {
        assertFalse(hounslow.removeStock("P001", 50));
        assertEquals(5, hounslow.getStock("P001"));
    }

    @Test
    void deliveryRetriesPartlyFulfilledRequest() {
        dc.addStock("P001", 80);
        im.checkAndRequest("S1", "P001", 40, deadline);
        im.checkAndRequest("S2", "P001", 60, deadline);
        im.processAllRequests();

        assertEquals(1, im.getUnfulfilled().size());

        int requeued = im.receiveDelivery("DC1", "P001", 100);
        assertEquals(1, requeued);
        im.processAllRequests();

        assertEquals(0, im.getUnfulfilled().size());
        assertEquals(40, hounslow.getStock("P001"));
        assertEquals(85, dc.getStock("P001"));
    }

    @Test
    void deliveryForDifferentProductDoesNotRequeue() {
        dc.addStock("P001", 20);
        im.checkAndRequest("S2", "P001", 60, deadline);
        im.processAllRequests();

        assertEquals(0, im.receiveDelivery("DC1", "P002", 50));
        assertEquals(1, im.getUnfulfilled().size());
    }

    @Test
    void cancelRemovesRequestFromQueue() {
        ReplenishmentRequest r = im.checkAndRequest("S2", "P001", 60, deadline);

        assertTrue(im.cancelRequest(r.getId()));
        assertEquals(0, im.getRequestManager().size());
        assertFalse(im.cancelRequest(999));
    }

    @Test
    void mergeSortOrdersNumbersAscending() {
        ArrayList<Integer> data = new ArrayList<>(List.of(5, 2, 9, 1, 5, 6));
        ArrayList<Integer> sorted = SortUtil.mergeSort(data, Comparator.naturalOrder());
        assertEquals(List.of(1, 2, 5, 5, 6, 9), sorted);
    }

    @Test
    void mergeSortHandlesEmptyList() {
        ArrayList<Integer> sorted = SortUtil.mergeSort(new ArrayList<Integer>(), Comparator.naturalOrder());
        assertEquals(0, sorted.size());
    }

    @Test
    void insertionSortGivesSameResultAsMergeSort() {
        ArrayList<Integer> data = new ArrayList<>(List.of(8, 3, 7, 3, 1, 9, 2));
        assertEquals(SortUtil.mergeSort(data, Comparator.naturalOrder()),
                SortUtil.insertionSort(data, Comparator.naturalOrder()));
    }

    @Test
    void binarySearchFindsProductsByCode() {
        ArrayList<Product> sorted = im.getProductsSortedByCode();
        assertEquals("Bread", im.findProductBinary(sorted, "P002").getName());
        assertNull(im.findProductBinary(sorted, "P999"));
    }

    @Test
    void productsAreRankedByCentreStock() {
        dc.addStock("P001", 100);
        dc.addStock("P002", 300);
        ArrayList<Product> ranked = im.rankProductsByCentreStock();
        assertEquals("P002", ranked.get(0).getCode());
        assertEquals("P001", ranked.get(1).getCode());
    }

    @Test
    void storesAreRankedByOutstandingRequirement() {
        im.checkAndRequest("S1", "P001", 40, deadline);
        im.checkAndRequest("S2", "P001", 60, deadline);
        ArrayList<Store> ranked = im.rankStoresByRequirement();
        assertEquals("Kingston Store", ranked.get(0).getName());
    }

    @Test
    void searchCombinesCategoryAndSupplier() {
        assertEquals(1, im.searchProducts("Dairy", "FarmHome", null).size());
        assertEquals(0, im.searchProducts("Dairy", "BakeHeaven", null).size());
    }

    @Test
    void searchByNamePartIsCaseInsensitiveAndNullIgnoresCriteria() {
        ArrayList<Product> found = im.searchProducts(null, null, "MIL");
        assertEquals(1, found.size());
        assertEquals("P001", found.get(0).getCode());
        assertEquals(2, im.searchProducts(null, null, null).size());
    }

    @Test
    void categoryBelowThresholdUsesStoreStock() {
        assertEquals(1, im.findInCategoryBelowThreshold("Dairy", "S1", 10).size());
        assertEquals(0, im.findInCategoryBelowThreshold("Dairy", "S1", 5).size());
        assertEquals(1, im.findInCategoryBelowThreshold("Bakery", "S1", 10).size());
    }

    @Test
    void centresWithAtLeastChecksQuantity() {
        dc.addStock("P001", 50);
        assertEquals(1, im.findCentresWithAtLeast("P001", 50).size());
        assertEquals(0, im.findCentresWithAtLeast("P001", 51).size());
    }

    @Test
    void storesWithShortagesAreFound() {
        assertEquals(2, im.findStoresWithShortages().size());
        hounslow.addStock("P001", 100);
        ArrayList<Store> shortages = im.findStoresWithShortages();
        assertEquals(1, shortages.size());
        assertEquals("Kingston Store", shortages.get(0).getName());
    }

    @Test
    void discontinuingProductCancelsItsRequests() {
        im.checkAndRequest("S2", "P001", 60, deadline);
        assertEquals(1, im.discontinueProduct("P001"));
        assertNull(im.findProduct("P001"));
        assertEquals(0, im.getRequestManager().size());
    }

    @Test
    void changingPriorityReordersTheQueue() {
        im.checkAndRequest("S1", "P001", 40, deadline);
        ReplenishmentRequest k = im.checkAndRequest("S2", "P001", 60, deadline);
        assertEquals("Kingston Store", im.getRequestManager().peekNext().getStore().getName());

        assertTrue(im.getRequestManager().changePriority(k.getId(), 3));
        assertEquals("Hounslow Store", im.getRequestManager().peekNext().getStore().getName());
        assertFalse(im.getRequestManager().changePriority(99999, 1));
    }

    @Test
    void escalationRaisesRequestsWithNearDeadlines() {
        im.checkAndRequest("S1", "P001", 40, LocalDate.now().plusDays(1));
        im.checkAndRequest("S2", "P001", 60, LocalDate.now().plusDays(10));
        assertEquals("Kingston Store", im.getRequestManager().peekNext().getStore().getName());

        int changed = im.escalateByDeadline(LocalDate.now(), 2);

        assertEquals(1, changed);
        assertEquals("Hounslow Store", im.getRequestManager().peekNext().getStore().getName());
    }

    @Test
    void demandSpikeRaisesPendingRequestsForThatProduct() {
        DemandAnalyser da = new DemandAnalyser();
        LocalDate today = LocalDate.now();
        da.recordSale(new SaleRecord("S1", "P001", 10, today.minusDays(2)));
        da.recordSale(new SaleRecord("S1", "P001", 12, today.minusDays(1)));
        da.recordSale(new SaleRecord("S1", "P001", 60, today));

        ReplenishmentRequest r = im.checkAndRequest("S1", "P001", 40, deadline);
        assertEquals(2, r.getPriority());

        assertEquals(1, im.escalateForDemandSpikes(da, 1.5));
        assertEquals(1, r.getPriority());
        assertEquals(0, im.escalateForDemandSpikes(da, 1.5));
    }

    private Store addRichmond() {
        Store richmond = new Store("S3", "Richmond Store");
        richmond.addStock("P001", 40);
        richmond.setMinLevel("P001", 20);
        im.addStore(richmond);
        return richmond;
    }

    private DemandAnalyser fastSellingRichmond(LocalDate today) {
        DemandAnalyser da = new DemandAnalyser();
        for (int d = 0; d < 4; d++) {
            da.recordSale(new SaleRecord("S3", "P001", 20, today.minusDays(d)));
            da.recordSale(new SaleRecord("S1", "P001", 5, today.minusDays(d)));
        }
        return da;
    }

    @Test
    void emergingShortageIsFoundBeforeStockFallsBelowMinimum() {
        addRichmond();
        LocalDate today = LocalDate.now();

        ArrayList<ShortageWarning> warnings = im.findEmergingShortages(fastSellingRichmond(today), today, 4, 3);

        assertEquals(1, warnings.size());
        assertEquals("Richmond Store", warnings.get(0).getStore().getName());
        assertEquals(2.0, warnings.get(0).getDaysOfCover(), 0.0001);
        assertNull(im.checkAndRequest("S3", "P001", 40, deadline));
    }

    @Test
    void earlyRequestsAreRaisedOnceForEmergingShortages() {
        addRichmond();
        LocalDate today = LocalDate.now();
        DemandAnalyser da = fastSellingRichmond(today);

        ArrayList<ReplenishmentRequest> raised =
                im.raiseEarlyRequests(im.findEmergingShortages(da, today, 4, 3), 7, today);

        assertEquals(1, raised.size());
        assertEquals(100, raised.get(0).getQuantityRequired());
        assertEquals(3, raised.get(0).getPriority());
        assertEquals(today.plusDays(2), raised.get(0).getDeadline());
        assertEquals(1, im.getRequestManager().size());
        assertEquals(0, im.findEmergingShortages(da, today, 4, 3).size());
    }

    @Test
    void salesOutsideTheWindowAreIgnored() {
        addRichmond();
        LocalDate today = LocalDate.now();
        DemandAnalyser da = new DemandAnalyser();
        da.recordSale(new SaleRecord("S3", "P001", 500, today.minusDays(10)));
        da.recordSale(new SaleRecord("S3", "P001", 4, today));

        assertEquals(0, im.findEmergingShortages(da, today, 4, 3).size());
    }

    @Test
    void addingADuplicateProductCodeIsRejected() {
        assertFalse(im.addProduct(new Product("P001", "Other milk", "Dairy", "Someone")));
        assertEquals("Milk 2L", im.findProduct("P001").getName());
        assertTrue(im.addProduct(new Product("P003", "Cheese", "Dairy", "FarmHome")));
        assertEquals(2, im.findByCategory("Dairy").size());
    }

    @Test
    void addingADuplicateStoreIdIsRejected() {
        assertFalse(im.addStore(new Store("S1", "Impostor Store")));
        assertEquals("Hounslow Store", im.getStore("S1").getName());
        assertTrue(im.addStore(new Store("S9", "Ealing Store")));
    }

    @Test
    void removingAProductClearsItsStockAndRequests() {
        dc.addStock("P001", 100);
        im.checkAndRequest("S2", "P001", 60, deadline);

        assertTrue(im.removeProduct("P001"));

        assertNull(im.findProduct("P001"));
        assertEquals(0, im.getRequestManager().size());
        assertEquals(0, dc.getStock("P001"));
        assertEquals(0, hounslow.getStock("P001"));
        assertEquals(0, hounslow.getMinLevel("P001"));
        assertFalse(im.removeProduct("P001"));
    }

    @Test
    void removingAStoreCancelsItsRequests() {
        im.checkAndRequest("S1", "P001", 40, deadline);
        im.checkAndRequest("S2", "P001", 60, deadline);
        dc.addStock("P001", 20);
        im.processNextRequest();
        assertEquals(1, im.getUnfulfilled().size());

        assertTrue(im.removeStore("S2"));

        assertNull(im.getStore("S2"));
        assertEquals(0, im.getUnfulfilled().size());
        assertEquals(1, im.getRequestManager().size());
        assertEquals("Hounslow Store", im.getRequestManager().peekNext().getStore().getName());
        assertFalse(im.removeStore("S2"));
    }

    @Test
    void removedStoreNoLongerReceivesStock() {
        dc.addStock("P001", 500);
        im.checkAndRequest("S1", "P001", 40, deadline);
        im.checkAndRequest("S2", "P001", 60, deadline);
        im.removeStore("S2");

        im.processAllRequests();

        assertEquals(0, kingston.getStock("P001"));
        assertEquals(465, dc.getStock("P001"));
    }

    @Test
    void availabilityDependsOnCentreStock() {
        assertFalse(im.isAvailable("P001"));
        dc.addStock("P001", 10);
        assertTrue(im.isAvailable("P001"));
        assertFalse(im.isAvailable("P999"));
    }

    @Test
    void updateStockSetsLevelsAndRejectsBadInput() {
        assertTrue(im.updateStock("S1", "P001", 50));
        assertEquals(50, hounslow.getStock("P001"));
        assertTrue(im.updateStock("DC1", "P001", 0));
        assertFalse(im.updateStock("S1", "P001", -5));
        assertFalse(im.updateStock("S1", "P999", 5));
        assertFalse(im.updateStock("NOPE", "P001", 5));
        assertEquals(50, hounslow.getStock("P001"));
    }

    @Test
    void productsBelowCentreThresholdUseNetworkTotals() {
        dc.addStock("P001", 100);
        assertEquals(1, im.findProductsBelowCentreThreshold(50).size());
        assertEquals(2, im.findProductsBelowCentreThreshold(101).size());
    }
}