import java.time.LocalDate;
import java.util.ArrayList;

public class AllocationDemo {
    private static final int[] WANTED   = {200, 150, 150, 150, 100};
    private static final int[] STOCK    = {0, 15, 30, 50, 60};
    private static final int[] PRIORITY = {1, 2, 2, 3, 3};
    private static final int[] DEMAND   = {150, 120, 100, 60, 40};
    private static final int[] DAYS     = {1, 3, 5, 7, 10};

    public static void main(String[] args) {
        AllocationStrategy[] strategies = {
                new GreedyPriorityStrategy(), new ProportionalStrategy(), new WeightedScoreStrategy(),
                new ReservedStockStrategy()};
        for (int centreStock : new int[]{500, 250}) {
            System.out.println("Centre holds " + centreStock + " units, stores want 750");
            System.out.printf("%-20s%5s%5s%5s%5s%5s%n", "Strategy", "S1", "S2", "S3", "S4", "S5");
            for (AllocationStrategy s : strategies) {
                run(s, centreStock);
            }
            System.out.println();
        }
    }

    private static void run(AllocationStrategy strategy, int centreStock) {
        InventoryManager im = new InventoryManager();
        im.addProduct(new Product("P001", "Milk 2L", "Dairy", "FarmHome"));
        DistributionCentre dc = new DistributionCentre("DC1", "London DC");
        dc.addStock("P001", centreStock);
        im.addCentre(dc);

        for (int i = 0; i < WANTED.length; i++) {
            Store store = new Store("S" + (i + 1), "Store " + (i + 1));
            store.addStock("P001", STOCK[i]);
            im.addStore(store);
            im.getRequestManager().addRequest(new ReplenishmentRequest(store, "P001", WANTED[i],
                    STOCK[i], PRIORITY[i], DEMAND[i], LocalDate.now().plusDays(DAYS[i])));
        }

        int[] got = new int[WANTED.length];
        for (AllocationResult r : im.allocateBatch("P001", strategy)) {
            int index = Integer.parseInt(r.getRequest().getStore().getId().substring(1)) - 1;
            got[index] = r.getQuantityAllocated();
        }

        int total = 0;
        int fullyMet = 0;
        double lowestFill = 1.0;
        StringBuilder columns = new StringBuilder();
        for (int i = 0; i < got.length; i++) {
            total += got[i];
            if (got[i] == WANTED[i]) {
                fullyMet++;
            }
            lowestFill = Math.min(lowestFill, (double) got[i] / WANTED[i]);
            columns.append(String.format("%5d", got[i]));
        }
        System.out.printf("%-20s%s | total %d | fully met %d | lowest fill %.0f%%%n",
                strategy.getName(), columns, total, fullyMet, lowestFill * 100);
    }
}