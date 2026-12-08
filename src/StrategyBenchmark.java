import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

public class StrategyBenchmark {
    private static final int[] SIZES = {100, 200, 500, 1000, 2000, 5000, 10000, 20000};
    private static final int RUNS = 11;
    private static Object sink;

    public static void main(String[] args) {
        timingBenchmark();
        System.out.println();
        fairnessComparison();
        System.out.println();
        weightSensitivity();
        System.out.println();
        cancelBenchmark();
        reprioritiseBenchmark();
        System.out.println();
        reserveSensitivity();
    }

    private static AllocationStrategy[] strategies() {
        return new AllocationStrategy[]{
                new GreedyPriorityStrategy(), new ProportionalStrategy(), new WeightedScoreStrategy(),
                new ReservedStockStrategy()};
    }

    private static ArrayList<ReplenishmentRequest> makeRequests(int n, long seed) {
        Random rnd = new Random(seed);
        ArrayList<ReplenishmentRequest> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Store s = new Store("S" + i, "Store " + i);
            int stock = rnd.nextInt(60);
            int quantity = 10 + rnd.nextInt(191);
            int priority = 1 + rnd.nextInt(3);
            int demand = 10 + rnd.nextInt(191);
            list.add(new ReplenishmentRequest(s, "P001", quantity, stock, priority, demand,
                    LocalDate.now().plusDays(1 + rnd.nextInt(14))));
        }
        return list;
    }

    private static ArrayList<ReplenishmentRequest> fiveStores() {
        int[] wanted = {200, 150, 150, 150, 100};
        int[] stock = {0, 15, 30, 50, 60};
        int[] priority = {1, 2, 2, 3, 3};
        int[] demand = {150, 120, 100, 60, 40};
        int[] days = {1, 3, 5, 7, 10};
        ArrayList<ReplenishmentRequest> list = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Store s = new Store("S" + (i + 1), "Store " + (i + 1));
            s.addStock("P001", stock[i]);
            list.add(new ReplenishmentRequest(s, "P001", wanted[i], stock[i], priority[i],
                    demand[i], LocalDate.now().plusDays(days[i])));
        }
        return list;
    }

    private static int totalWanted(ArrayList<ReplenishmentRequest> requests) {
        int sum = 0;
        for (ReplenishmentRequest r : requests) {
            sum += r.getQuantityRemaining();
        }
        return sum;
    }

    private static double median(Runnable task) {
        task.run();
        double[] times = new double[RUNS];
        for (int i = 0; i < RUNS; i++) {
            long start = System.nanoTime();
            task.run();
            times[i] = (System.nanoTime() - start) / 1_000_000.0;
        }
        Arrays.sort(times);
        return times[RUNS / 2];
    }

    private static void timingBenchmark() {
        System.out.println("ALLOCATION TIME (ms to split stock between n requests, median of " + RUNS + " runs)");
        System.out.printf("%8s %12s %14s %12s %12s%n", "requests", "greedy", "proportional", "weighted", "reserved");
        for (int n : SIZES) {
            ArrayList<ReplenishmentRequest> reqs = makeRequests(n, 42);
            int available = (int) (0.6 * totalWanted(reqs));
            AllocationStrategy[] all = strategies();
            double[] ms = new double[all.length];
            for (int i = 0; i < all.length; i++) {
                AllocationStrategy s = all[i];
                ms[i] = median(() -> { for (int k = 0; k < 20; k++) { sink = s.allocate(reqs, available); } }) / 20;
            }
            System.out.printf("%8d %12.2f %14.2f %12.2f %12.2f%n", n, ms[0], ms[1], ms[2], ms[3]);
        }
    }

    private static void fairnessComparison() {
        System.out.println("FAIRNESS (1000 requests; centre stock as a share of total demand)");
        for (double fraction : new double[]{0.3, 0.6, 0.9}) {
            ArrayList<ReplenishmentRequest> reqs = makeRequests(1000, 42);
            int available = (int) (fraction * totalWanted(reqs));
            System.out.printf("%nCentre holds %d units (%.0f%% of demand)%n", available, fraction * 100);
            System.out.printf("%-20s %8s %12s %10s %12s %8s%n",
                    "Strategy", "used", "urgent fill", "fully met", "lowest fill", "Jain");
            for (AllocationStrategy s : strategies()) {
                int[] a = s.allocate(reqs, available);
                System.out.printf("%-20s %8d %11.0f%% %10d %11.0f%% %8.3f%n", s.getName(),
                        StrategyEvaluator.total(a),
                        100 * StrategyEvaluator.urgentFill(reqs, a),
                        StrategyEvaluator.fullyMet(reqs, a),
                        100 * StrategyEvaluator.lowestFill(reqs, a),
                        StrategyEvaluator.jainIndex(reqs, a));
            }
        }
    }

    private static void weightSensitivity() {
        System.out.println("WEIGHT SENSITIVITY (five stores, 750 units wanted; other weights keep their ratios)");
        double[] priorityWeights = {0.05, 0.20, 0.35, 0.50, 0.65, 0.80};
        for (int centre : new int[]{500, 250}) {
            System.out.printf("%nCentre holds %d units%n", centre);
            System.out.printf("%16s %5s %5s %5s %5s %5s %9s %8s%n",
                    "priority weight", "S1", "S2", "S3", "S4", "S5", "S1 fill", "Jain");
            for (double w : priorityWeights) {
                double scale = (1 - w) / 0.65;
                WeightedScoreStrategy s = new WeightedScoreStrategy(new HashMap<>(), w,
                        0.25 * scale, 0.15 * scale, 0.10 * scale, 0.15 * scale);
                ArrayList<ReplenishmentRequest> reqs = fiveStores();
                int[] a = s.allocate(reqs, centre);
                System.out.printf("%16.2f %5d %5d %5d %5d %5d %8.0f%% %8.3f%n", w,
                        a[0], a[1], a[2], a[3], a[4],
                        100.0 * a[0] / reqs.get(0).getQuantityRemaining(),
                        StrategyEvaluator.jainIndex(reqs, a));
            }
        }
    }

    private static void cancelBenchmark() {
        System.out.println("CANCELLING 10% OF QUEUED REQUESTS (ms, median of " + RUNS + " runs)");
        System.out.printf("%8s %16s %14s%n", "requests", "PriorityQueue", "indexed heap");
        for (int n : new int[]{1000, 2000, 4000, 8000, 16000, 32000}) {
            ArrayList<ReplenishmentRequest> reqs = makeRequests(n, 42);
            ArrayList<ReplenishmentRequest> shuffled = new ArrayList<>(reqs);
            Collections.shuffle(shuffled, new Random(1));
            List<ReplenishmentRequest> victims = shuffled.subList(0, n / 10);

            double[] javaTimes = new double[RUNS];
            double[] indexedTimes = new double[RUNS];
            for (int r = -1; r < RUNS; r++) {
                PriorityQueue<ReplenishmentRequest> pq = new PriorityQueue<>(RequestManager.ORDER);
                IndexedRequestQueue iq = new IndexedRequestQueue(RequestManager.ORDER);
                for (ReplenishmentRequest x : reqs) {
                    pq.add(x);
                    iq.add(x);
                }

                long t0 = System.nanoTime();
                for (ReplenishmentRequest v : victims) {
                    pq.remove(v);
                }
                long t1 = System.nanoTime();
                for (ReplenishmentRequest v : victims) {
                    iq.remove(v.getId());
                }
                long t2 = System.nanoTime();

                if (r >= 0) {
                    javaTimes[r] = (t1 - t0) / 1_000_000.0;
                    indexedTimes[r] = (t2 - t1) / 1_000_000.0;
                }
            }
            Arrays.sort(javaTimes);
            Arrays.sort(indexedTimes);
            System.out.printf("%8d %16.2f %14.2f%n", n, javaTimes[RUNS / 2], indexedTimes[RUNS / 2]);
            System.out.println();
        }
    }

    private static void reprioritiseBenchmark() {
        System.out.println("RE-PRIORITISING 10% OF QUEUED REQUESTS (ms, median of " + RUNS + " runs)");
        System.out.printf("%8s %26s %14s%n", "requests", "PriorityQueue remove+add", "indexed update");
        for (int n : new int[]{1000, 2000, 4000, 8000, 16000, 32000}) {
            ArrayList<Integer> picks = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                picks.add(i);
            }
            Collections.shuffle(picks, new Random(1));
            List<Integer> chosen = picks.subList(0, n / 10);

            double[] javaTimes = new double[RUNS];
            double[] indexedTimes = new double[RUNS];
            for (int r = -1; r < RUNS; r++) {
                ArrayList<ReplenishmentRequest> listA = makeRequests(n, 42);
                ArrayList<ReplenishmentRequest> listB = makeRequests(n, 42);
                PriorityQueue<ReplenishmentRequest> pq = new PriorityQueue<>(RequestManager.ORDER);
                IndexedRequestQueue iq = new IndexedRequestQueue(RequestManager.ORDER);
                for (ReplenishmentRequest x : listA) {
                    pq.add(x);
                }
                for (ReplenishmentRequest x : listB) {
                    iq.add(x);
                }

                long t0 = System.nanoTime();
                for (int idx : chosen) {
                    ReplenishmentRequest x = listA.get(idx);
                    pq.remove(x);
                    x.setPriority(1);
                    pq.add(x);
                }
                long t1 = System.nanoTime();
                for (int idx : chosen) {
                    ReplenishmentRequest x = listB.get(idx);
                    x.setPriority(1);
                    iq.update(x.getId());
                }
                long t2 = System.nanoTime();

                if (r >= 0) {
                    javaTimes[r] = (t1 - t0) / 1_000_000.0;
                    indexedTimes[r] = (t2 - t1) / 1_000_000.0;
                }
            }
            Arrays.sort(javaTimes);
            Arrays.sort(indexedTimes);
            System.out.printf("%8d %26.2f %14.2f%n", n, javaTimes[RUNS / 2], indexedTimes[RUNS / 2]);
        }
    }

    private static void reserveSensitivity() {
        System.out.println("RESERVE SENSITIVITY (share of stock reserved for priority-1 requests)");
        double[] shares = {0.0, 0.2, 0.4, 0.6, 0.8, 1.0};

        System.out.println();
        System.out.println("Five stores, 750 units wanted, centre holds 250");
        System.out.printf("%8s %5s %5s %5s %5s %5s %9s %8s%n",
                "reserve", "S1", "S2", "S3", "S4", "S5", "S1 fill", "Jain");
        for (double share : shares) {
            ReservedStockStrategy s = new ReservedStockStrategy(share, new HashMap<>());
            ArrayList<ReplenishmentRequest> reqs = fiveStores();
            int[] a = s.allocate(reqs, 250);
            System.out.printf("%7.0f%% %5d %5d %5d %5d %5d %8.0f%% %8.3f%n", share * 100,
                    a[0], a[1], a[2], a[3], a[4],
                    100.0 * a[0] / reqs.get(0).getQuantityRemaining(),
                    StrategyEvaluator.jainIndex(reqs, a));
        }

        System.out.println();
        System.out.println("1000 random requests, centre holds 30% of demand");
        System.out.printf("%8s %12s %10s %12s %8s%n", "reserve", "urgent fill", "fully met", "lowest fill", "Jain");
        ArrayList<ReplenishmentRequest> reqs = makeRequests(1000, 42);
        int available = (int) (0.3 * totalWanted(reqs));
        for (double share : shares) {
            ReservedStockStrategy s = new ReservedStockStrategy(share, new HashMap<>());
            int[] a = s.allocate(reqs, available);
            System.out.printf("%7.0f%% %11.0f%% %10d %11.0f%% %8.3f%n", share * 100,
                    100 * StrategyEvaluator.urgentFill(reqs, a),
                    StrategyEvaluator.fullyMet(reqs, a),
                    100 * StrategyEvaluator.lowestFill(reqs, a),
                    StrategyEvaluator.jainIndex(reqs, a));
        }
    }
}