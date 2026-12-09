import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;

public class Simulator {

    public static class Config {
        public int stores = 50;
        public int products = 50;
        public int centres = 3;
        public int days = 30;
        public long seed = 42;
        public double supplyFactor = 0.7;
        public int centreStartDays = 3;
        public int deliveryEvery = 3;
        public boolean earlyWarning = true;
        public AllocationStrategy strategy = new WeightedScoreStrategy();
    }

    public static class Result {
        public long unitsSold;
        public long unitsLost;
        public long stockoutDays;
        public int requestsRaised;
        public int requestsFulfilled;
        public long salesRecords;
        public double millis;
        public double heapMb;
        public double warningMillis;
        public double allocationMillis;

        public double fillRate() {
            long total = unitsSold + unitsLost;
            return total == 0 ? 1.0 : (double) unitsSold / total;
        }

        public double fulfilledShare() {
            return requestsRaised == 0 ? 1.0 : (double) requestsFulfilled / requestsRaised;
        }
    }

    private static Object sink;

    public static Result run(Config cfg) {
        sink = null;
        long startNanos = System.nanoTime();
        Random rnd = new Random(cfg.seed);
        int storeCount = cfg.stores;
        int productCount = cfg.products;
        int centreCount = cfg.centres;

        InventoryManager im = new InventoryManager();
        DemandAnalyser analyser = new DemandAnalyser();

        String[] codes = new String[productCount];
        for (int p = 0; p < productCount; p++) {
            codes[p] = String.format("P%04d", p);
            im.addProduct(new Product(codes[p], "Product " + p, "Cat" + (p % 8), "Supplier" + (p % 5)));
        }

        int[][] rate = new int[storeCount][productCount];
        long[] networkDaily = new long[productCount];
        for (int s = 0; s < storeCount; s++) {
            for (int p = 0; p < productCount; p++) {
                rate[s][p] = 1 + rnd.nextInt(6) * (1 + p % 4);
                networkDaily[p] += rate[s][p];
            }
        }

        Store[] stores = new Store[storeCount];
        for (int s = 0; s < storeCount; s++) {
            stores[s] = new Store("S" + s, "Store " + s);
            for (int p = 0; p < productCount; p++) {
                stores[s].addStock(codes[p], rate[s][p] * 4);
                stores[s].setMinLevel(codes[p], rate[s][p] * 2);
            }
            im.addStore(stores[s]);
        }

        DistributionCentre[] centres = new DistributionCentre[centreCount];
        for (int c = 0; c < centreCount; c++) {
            centres[c] = new DistributionCentre("DC" + c, "Centre " + c);
            for (int p = 0; p < productCount; p++) {
                centres[c].addStock(codes[p], (int) (networkDaily[p] * cfg.centreStartDays / centreCount));
            }
            im.addCentre(centres[c]);
        }

        HashSet<String> open = new HashSet<>();
        Result result = new Result();
        LocalDate start = LocalDate.of(2026, 1, 1);

        for (int day = 0; day < cfg.days; day++) {
            LocalDate today = start.plusDays(day);

            for (int s = 0; s < storeCount; s++) {
                for (int p = 0; p < productCount; p++) {
                    double factor = 0.5 + rnd.nextDouble();
                    if (day >= cfg.days - 5 && p % 10 == 0) {
                        factor *= 3;
                    }
                    int wanted = (int) Math.round(rate[s][p] * factor);
                    int sold = Math.min(wanted, stores[s].getStock(codes[p]));
                    if (sold > 0) {
                        stores[s].removeStock(codes[p], sold);
                        analyser.recordSale(new SaleRecord(stores[s].getId(), codes[p], sold, today));
                        result.salesRecords++;
                    }
                    result.unitsSold += sold;
                    result.unitsLost += wanted - sold;
                    if (wanted > sold) {
                        result.stockoutDays++;
                    }
                }
            }

            for (int s = 0; s < storeCount; s++) {
                for (int p = 0; p < productCount; p++) {
                    String key = stores[s].getId() + "|" + codes[p];
                    if (open.contains(key) || !stores[s].isBelowMinimum(codes[p])) {
                        continue;
                    }
                    ReplenishmentRequest r = im.checkAndRequest(stores[s].getId(), codes[p],
                            rate[s][p], today.plusDays(2));
                    if (r != null) {
                        open.add(key);
                        result.requestsRaised++;
                    }
                }
            }

            long phaseStart = System.nanoTime();
            if (cfg.earlyWarning) {
                ArrayList<ShortageWarning> warnings = im.findEmergingShortages(analyser, today, 4, 3);
                for (ReplenishmentRequest r : im.raiseEarlyRequests(warnings, 7, today)) {
                    open.add(r.getStore().getId() + "|" + r.getProductCode());
                    result.requestsRaised++;
                }
            }
            result.warningMillis += (System.nanoTime() - phaseStart) / 1_000_000.0;

            im.escalateByDeadline(today, 1);

            phaseStart = System.nanoTime();
            cfg.strategy.setToday(today);

            for (int p = 0; p < productCount; p++) {
                for (AllocationResult r : im.allocateBatch(codes[p], cfg.strategy)) {
                    if (r.getRequest().isFulfilled()) {
                        open.remove(r.getRequest().getStore().getId() + "|" + codes[p]);
                        result.requestsFulfilled++;
                    }
                }
            }
            result.allocationMillis += (System.nanoTime() - phaseStart) / 1_000_000.0;

            if (day % cfg.deliveryEvery == cfg.deliveryEvery - 1) {
                for (int c = 0; c < centreCount; c++) {
                    for (int p = 0; p < productCount; p++) {
                        int quantity = (int) (networkDaily[p] * cfg.deliveryEvery * cfg.supplyFactor / centreCount);
                        im.receiveDelivery(centres[c].getId(), codes[p], quantity);
                    }
                }
            }
        }

        result.millis = (System.nanoTime() - startNanos) / 1_000_000.0;
        System.gc();
        Runtime rt = Runtime.getRuntime();
        result.heapMb = (rt.totalMemory() - rt.freeMemory()) / (1024.0 * 1024.0);
        sink = im;
        sink = analyser;
        return result;
    }

    public static void main(String[] args) {
        strategyComparison();
        System.out.println();
        supplySweep();
        System.out.println();
        seedStudy();
        System.out.println();
        scalingTable();
    }

    private static void strategyComparison() {
        System.out.println("SIMULATION: 50 stores, 50 products, 3 centres, 30 days, supply covers 70% of demand");
        System.out.printf("%-20s %6s %10s %11s %10s %11s%n",
                "Strategy", "early", "fill rate", "lost days", "requests", "fully met");
        for (boolean early : new boolean[]{false, true}) {
            AllocationStrategy[] all = {new GreedyPriorityStrategy(), new ProportionalStrategy(),
                    new WeightedScoreStrategy(), new ReservedStockStrategy()};
            for (AllocationStrategy s : all) {
                Config cfg = new Config();
                cfg.strategy = s;
                cfg.earlyWarning = early;
                Result r = run(cfg);
                System.out.printf("%-20s %6s %9.1f%% %11d %10d %10.1f%%%n", s.getName(),
                        early ? "on" : "off", 100 * r.fillRate(), r.stockoutDays,
                        r.requestsRaised, 100 * r.fulfilledShare());
            }
        }
    }

    private static void scalingTable() {
        Config warm = new Config();
        warm.stores = 25;
        run(warm);
        System.out.println("SCALING (weighted score, early warning on, 50 products, 3 centres, 30 days, median of 3 runs)");
        System.out.printf("%7s %9s %11s %9s %10s %11s %9s %9s %9s%n",
                "stores", "pairs", "sales recs", "requests", "total ms", "ms per day", "heap MB", "warn ms", "alloc ms");
        for (int stores : new int[]{25, 50, 100, 200, 400}) {
            double[] times = new double[3];
            Result last = null;
            for (int i = 0; i < 3; i++) {
                Config cfg = new Config();
                cfg.stores = stores;
                last = run(cfg);
                times[i] = last.millis;
            }
            Arrays.sort(times);
            System.out.printf("%7d %9d %11d %9d %10.0f %11.1f %9.1f %9.0f %9.0f%n", stores, stores * 50,
                    last.salesRecords, last.requestsRaised, times[1], times[1] / 30, last.heapMb,
                    last.warningMillis, last.allocationMillis);
        }
    }

    private static void supplySweep() {
        System.out.println("SUPPLY SWEEP (50 stores, 50 products, 3 centres, 30 days, early warning on)");
        System.out.println("Fill rate (units sold / units wanted) and, in brackets, days with unmet demand");
        System.out.printf("%7s %18s %18s %18s %18s%n", "supply", "greedy", "proportional", "weighted", "reserved");
        for (double supply : new double[]{0.5, 0.6, 0.7, 0.8, 0.9, 1.0}) {
            StringBuilder row = new StringBuilder(String.format("%6.0f%%", supply * 100));
            AllocationStrategy[] all = {new GreedyPriorityStrategy(), new ProportionalStrategy(),
                    new WeightedScoreStrategy(), new ReservedStockStrategy()};
            for (AllocationStrategy s : all) {
                Config cfg = new Config();
                cfg.supplyFactor = supply;
                cfg.strategy = s;
                Result r = run(cfg);
                row.append(String.format(" %9.1f%% (%5d)", 100 * r.fillRate(), r.stockoutDays));
            }
            System.out.println(row);
        }
    }

    private static AllocationStrategy[] newStrategies() {
        return new AllocationStrategy[]{new GreedyPriorityStrategy(), new ProportionalStrategy(),
                new WeightedScoreStrategy(), new ReservedStockStrategy()};
    }

    private static double mean(double[] v) {
        double sum = 0;
        for (double x : v) {
            sum += x;
        }
        return sum / v.length;
    }

    private static double stdDev(double[] v) {
        double m = mean(v);
        double sum = 0;
        for (double x : v) {
            sum += (x - m) * (x - m);
        }
        return Math.sqrt(sum / (v.length - 1));
    }

    private static void seedStudy() {
        int seeds = 10;
        int count = newStrategies().length;
        double[][] fill = new double[count][seeds];
        double[][] lost = new double[count][seeds];
        int[] fewest = new int[count];
        String[] names = new String[count];

        for (int k = 0; k < seeds; k++) {
            AllocationStrategy[] all = newStrategies();
            int best = 0;
            for (int i = 0; i < count; i++) {
                Config cfg = new Config();
                cfg.seed = 100 + k;
                cfg.supplyFactor = 0.7;
                cfg.strategy = all[i];
                Result r = run(cfg);
                names[i] = all[i].getName();
                fill[i][k] = 100 * r.fillRate();
                lost[i][k] = r.stockoutDays;
                if (lost[i][k] < lost[best][k]) {
                    best = i;
                }
            }
            fewest[best]++;
        }

        System.out.println("SEED STUDY (70% supply, early warning on, " + seeds + " seeds, 50 stores, 50 products, 30 days)");
        System.out.printf("%-20s %9s %8s %11s %9s %17s %12s%n", "Strategy", "fill %", "std dev",
                "lost days", "std dev", "vs greedy (mean)", "fewest lost");
        for (int i = 0; i < count; i++) {
            double diff = 0;
            for (int k = 0; k < seeds; k++) {
                diff += lost[i][k] - lost[0][k];
            }
            diff /= seeds;
            System.out.printf("%-20s %9.2f %8.2f %11.0f %9.0f %17.0f %9d/%d%n", names[i],
                    mean(fill[i]), stdDev(fill[i]), mean(lost[i]), stdDev(lost[i]), diff, fewest[i], seeds);
        }
    }
}