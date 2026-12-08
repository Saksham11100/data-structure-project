import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

public class DemandAnalyser {
    private final ArrayList<SaleRecord> sales = new ArrayList<>();

    public void recordSale(SaleRecord s) { sales.add(s); }

    public int size() { return sales.size(); }

    public HashMap<String, Integer> demandByProduct() {
        HashMap<String, Integer> totals = new HashMap<>();
        for (SaleRecord s : sales) {
            totals.merge(s.getProductCode(), s.getQuantity(), Integer::sum);
        }
        return totals;
    }

    public HashMap<String, Integer> demandByStore() {
        HashMap<String, Integer> totals = new HashMap<>();
        for (SaleRecord s : sales) {
            totals.merge(s.getStoreId(), s.getQuantity(), Integer::sum);
        }
        return totals;
    }

    private ArrayList<String> rankKeys(HashMap<String, Integer> totals, int n) {
        ArrayList<Map.Entry<String, Integer>> sorted = SortUtil.mergeSort(
                new ArrayList<>(totals.entrySet()),
                (a, b) -> {
                    int c = Integer.compare(b.getValue(), a.getValue());
                    return c != 0 ? c : a.getKey().compareTo(b.getKey());
                });
        ArrayList<String> keys = new ArrayList<>();
        for (int i = 0; i < Math.min(n, sorted.size()); i++) {
            keys.add(sorted.get(i).getKey());
        }
        return keys;
    }

    public ArrayList<String> topProducts(int n) { return rankKeys(demandByProduct(), n); }

    public ArrayList<String> topStores(int n) { return rankKeys(demandByStore(), n); }

    public ArrayList<String> lowDemandProducts(List<String> allCodes, int threshold) {
        HashMap<String, Integer> totals = demandByProduct();
        ArrayList<String> result = new ArrayList<>();
        for (String code : allCodes) {
            if (totals.getOrDefault(code, 0) < threshold) {
                result.add(code);
            }
        }
        return result;
    }

    public ArrayList<String> consistentlyHighStores(int minDaily) {
        TreeSet<LocalDate> allDates = new TreeSet<>();
        HashMap<String, HashMap<LocalDate, Integer>> perStore = new HashMap<>();
        for (SaleRecord s : sales) {
            allDates.add(s.getDate());
            perStore.computeIfAbsent(s.getStoreId(), k -> new HashMap<>())
                    .merge(s.getDate(), s.getQuantity(), Integer::sum);
        }
        ArrayList<String> result = new ArrayList<>();
        for (Map.Entry<String, HashMap<LocalDate, Integer>> e : perStore.entrySet()) {
            boolean consistent = true;
            for (LocalDate d : allDates) {
                if (e.getValue().getOrDefault(d, 0) < minDaily) {
                    consistent = false;
                    break;
                }
            }
            if (consistent) {
                result.add(e.getKey());
            }
        }
        return SortUtil.mergeSort(result, Comparator.naturalOrder());
    }

    public boolean hasDemandSpike(String productCode, double factor) {
        TreeMap<LocalDate, Integer> perDay = new TreeMap<>();
        for (SaleRecord s : sales) {
            if (s.getProductCode().equals(productCode)) {
                perDay.merge(s.getDate(), s.getQuantity(), Integer::sum);
            }
        }
        if (perDay.size() < 2) {
            return false;
        }
        int latest = perDay.lastEntry().getValue();
        int earlierTotal = 0;
        for (int q : perDay.headMap(perDay.lastKey()).values()) {
            earlierTotal += q;
        }
        double earlierAverage = (double) earlierTotal / (perDay.size() - 1);
        return latest > factor * earlierAverage;
    }

    public HashMap<String, HashMap<String, Integer>> recentUnits(LocalDate today, int windowDays) {
        LocalDate first = today.minusDays(windowDays - 1);
        HashMap<String, HashMap<String, Integer>> result = new HashMap<>();
        for (SaleRecord s : sales) {
            if (s.getDate().isBefore(first) || s.getDate().isAfter(today)) {
                continue;
            }
            result.computeIfAbsent(s.getStoreId(), k -> new HashMap<>())
                    .merge(s.getProductCode(), s.getQuantity(), Integer::sum);
        }
        return result;
    }
}