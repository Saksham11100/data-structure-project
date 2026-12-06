import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Random;

public class Benchmark {
    private static final int[] SIZES = {1000, 2000, 4000, 8000, 16000, 32000};
    private static final int RUNS = 5;
    private static final int LOOKUPS = 10000;
    private static final int PRODUCTS = 50;
    private static final int CENTRES = 5;

    private static Object sink;

    public static void main(String[] args) {
        sortingBenchmark();
        searchBenchmark();
        allocationBenchmark();
        demandBenchmark();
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

    private static String code(int p) {
        return String.format("P%03d", p);
    }

    private static void sortingBenchmark() {
        System.out.println("SORTING (ms, median of " + RUNS + " runs, * = input already sorted)");
        System.out.printf("%8s %12s %12s %12s %12s %12s%n",
                "n", "merge", "insertion", "built-in", "insertion*", "merge*");
        Random rnd = new Random(42);
        for (int n : SIZES) {
            ArrayList<Integer> random = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                random.add(rnd.nextInt(1_000_000));
            }
            ArrayList<Integer> sorted = new ArrayList<>(random);
            Collections.sort(sorted);

            double merge = median(() -> sink = SortUtil.mergeSort(random, Comparator.naturalOrder()));
            double insertion = median(() -> sink = SortUtil.insertionSort(random, Comparator.naturalOrder()));
            double builtIn = median(() -> {
                ArrayList<Integer> copy = new ArrayList<>(random);
                Collections.sort(copy);
                sink = copy;
            });
            double insertionSorted = median(() -> sink = SortUtil.insertionSort(sorted, Comparator.naturalOrder()));
            double mergeSorted = median(() -> sink = SortUtil.mergeSort(sorted, Comparator.naturalOrder()));

            System.out.printf("%8d %12.2f %12.2f %12.2f %12.2f %12.2f%n",
                    n, merge, insertion, builtIn, insertionSorted, mergeSorted);
        }
    }

    private static Product linearSearch(ArrayList<Product> list, String code) {
        for (Product p : list) {
            if (p.getCode().equals(code)) {
                return p;
            }
        }
        return null;
    }

    private static void searchBenchmark() {
        System.out.println();
        System.out.println("SEARCH (ms for " + LOOKUPS + " lookups, median of " + RUNS + " runs)");
        System.out.printf("%8s %12s %12s %12s %16s%n",
                "n", "linear", "binary", "hashmap", "sort once (ms)");
        Random rnd = new Random(42);
        for (int n : SIZES) {
            InventoryManager im = new InventoryManager();
            ArrayList<Product> unsorted = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                Product p = new Product(String.format("P%06d", i), "Product " + i,
                        "Cat" + (i % 10), "Supplier" + (i % 7));
                im.addProduct(p);
                unsorted.add(p);
            }
            Collections.shuffle(unsorted, rnd);

            String[] targets = new String[LOOKUPS];
            for (int i = 0; i < LOOKUPS; i++) {
                targets[i] = String.format("P%06d", rnd.nextInt(n));
            }

            ArrayList<Product> sortedList = im.getProductsSortedByCode();
            double sortOnce = median(() -> sink = im.getProductsSortedByCode());
            double linear = median(() -> {
                for (String t : targets) {
                    sink = linearSearch(unsorted, t);
                }
            });
            double binary = median(() -> {
                for (String t : targets) {
                    sink = im.findProductBinary(sortedList, t);
                }
            });
            double hash = median(() -> {
                for (String t : targets) {
                    sink = im.findProduct(t);
                }
            });

            System.out.printf("%8d %12.3f %12.3f %12.3f %16.2f%n",
                    n, linear, binary, hash, sortOnce);
        }
    }

    private static InventoryManager buildSystem(int stores, Random rnd) {
        InventoryManager im = new InventoryManager();
        for (int p = 0; p < PRODUCTS; p++) {
            im.addProduct(new Product(code(p), "Product " + p, "Cat" + (p % 5), "Supplier" + (p % 3)));
        }
        for (int c = 0; c < CENTRES; c++) {
            DistributionCentre dc = new DistributionCentre("DC" + c, "Centre " + c);
            for (int p = 0; p < PRODUCTS; p++) {
                dc.addStock(code(p), 10_000_000);
            }
            im.addCentre(dc);
        }
        for (int s = 0; s < stores; s++) {
            Store st = new Store("S" + s, "Store " + s);
            st.addStock(code(s % PRODUCTS), rnd.nextInt(20));
            st.setMinLevel(code(s % PRODUCTS), 20);
            im.addStore(st);
        }
        return im;
    }

    private static void allocationBenchmark() {
        System.out.println();
        System.out.println("REPLENISHMENT (ms, median of " + RUNS + " runs)");
        System.out.printf("%8s %14s %14s %18s%n",
                "requests", "register", "process all", "per request (us)");
        for (int n : SIZES) {
            double[] register = new double[RUNS];
            double[] process = new double[RUNS];
            for (int r = -1; r < RUNS; r++) {
                Random rnd = new Random(42);
                InventoryManager im = buildSystem(n, rnd);

                long t0 = System.nanoTime();
                for (int s = 0; s < n; s++) {
                    im.checkAndRequest("S" + s, code(s % PRODUCTS), 10,
                            LocalDate.now().plusDays(1 + rnd.nextInt(14)));
                }
                long t1 = System.nanoTime();
                sink = im.processAllRequests();
                long t2 = System.nanoTime();

                if (r >= 0) {
                    register[r] = (t1 - t0) / 1_000_000.0;
                    process[r] = (t2 - t1) / 1_000_000.0;
                }
            }
            Arrays.sort(register);
            Arrays.sort(process);
            double medianProcess = process[RUNS / 2];
            System.out.printf("%8d %14.2f %14.2f %18.2f%n",
                    n, register[RUNS / 2], medianProcess, medianProcess * 1000 / n);
        }
    }

    private static void demandBenchmark() {
        System.out.println();
        System.out.println("DEMAND ANALYSIS (ms, median of " + RUNS + " runs)");
        System.out.printf("%10s %14s %14s %14s%n", "sales", "by product", "top 10", "spike check");
        for (int n : SIZES) {
            int records = n * 10;
            Random rnd = new Random(42);
            DemandAnalyser da = new DemandAnalyser();
            LocalDate start = LocalDate.of(2026, 1, 1);
            for (int i = 0; i < records; i++) {
                da.recordSale(new SaleRecord("S" + rnd.nextInt(20), code(rnd.nextInt(PRODUCTS)),
                        1 + rnd.nextInt(20), start.plusDays(rnd.nextInt(30))));
            }

            double byProduct = median(() -> sink = da.demandByProduct());
            double top = median(() -> sink = da.topProducts(10));
            double spike = median(() -> sink = da.hasDemandSpike("P001", 1.5));

            System.out.printf("%10d %14.2f %14.2f %14.2f%n", records, byProduct, top, spike);
        }
    }
}