import java.util.ArrayList;
import java.util.HashMap;
import java.util.Comparator;

public class InventoryManager {
    private HashMap<String, Product> products = new HashMap<>();
    private HashMap<String, Store> stores = new HashMap<>();
    private HashMap<String, DistributionCentre> centres = new HashMap<>();
    private RequestManager requestManager = new RequestManager();
    private ArrayList<ReplenishmentRequest> unfulfilled = new ArrayList<>();

    public boolean addProduct(Product p) {
        if (products.containsKey(p.getCode())) {
            return false;
        }
        products.put(p.getCode(), p);
        return true;
    }

    public boolean removeProduct(String code) {
        if (!products.containsKey(code)) {
            return false;
        }
        discontinueProduct(code);
        return true;
    }

    public boolean addStore(Store s) {
        if (stores.containsKey(s.getId())) {
            return false;
        }
        stores.put(s.getId(), s);
        return true;
    }

    public boolean removeStore(String id) {
        Store s = stores.remove(id);
        if (s == null) {
            return false;
        }
        for (ReplenishmentRequest r : requestManager.getAll()) {
            if (r.getStore().getId().equals(id)) {
                requestManager.cancel(r.getId());
            }
        }
        unfulfilled.removeIf(r -> r.getStore().getId().equals(id));
        return true;
    }

    public boolean addCentre(DistributionCentre dc) {
        if (centres.containsKey(dc.getId())) {
            return false;
        }
        centres.put(dc.getId(), dc);
        return true;
    }

    public Product findProduct(String code) {
        return products.get(code);
    }

    public Store getStore(String id) {
        return stores.get(id);
    }

    public ArrayList<Product> findByCategory(String category) {
        ArrayList<Product> result = new ArrayList<>();
        for (Product p : products.values()) {
            if (p.getCategory().equalsIgnoreCase(category)) {
                result.add(p);
            }
        }
        return result;
    }

    public ArrayList<DistributionCentre> findCentresWithProduct(String code) {
        ArrayList<DistributionCentre> result = new ArrayList<>();
        for (DistributionCentre dc : centres.values()) {
            if (dc.getStock(code) > 0) {
                result.add(dc);
            }
        }
        return result;
    }

    public ArrayList<Product> findBelowThreshold(String storeId, int threshold) {
        ArrayList<Product> result = new ArrayList<>();
        Store s = stores.get(storeId);
        if (s == null) return result;
        for (Product p : products.values()) {
            if (s.getStock(p.getCode()) < threshold) {
                result.add(p);
            }
        }
        return result;
    }

    public RequestManager getRequestManager() {
        return requestManager;
    }

    public Store getStoreById(String id) {
        return stores.get(id);
    }

    public ReplenishmentRequest checkAndRequest(String storeId, String productCode,
                                                int expectedDemand, java.time.LocalDate deadline) {
        Store s = stores.get(storeId);
        if (s == null || !s.isBelowMinimum(productCode)) {
            return null;
        }
        int current = s.getStock(productCode);
        int min = s.getMinLevel(productCode);
        int quantity = (min * 2) - current;

        int priority;
        if (current == 0) {
            priority = 1;
        } else if (current < min / 2) {
            priority = 2;
        } else {
            priority = 3;
        }

        ReplenishmentRequest r = new ReplenishmentRequest(s, productCode, quantity,
                current, priority, expectedDemand, deadline);
        requestManager.addRequest(r);
        return r;
    }

    private DistributionCentre findBestCentre(String productCode) {
        DistributionCentre best = null;
        for (DistributionCentre dc : centres.values()) {
            if (dc.getStock(productCode) > 0) {
                if (best == null || dc.getStock(productCode) > best.getStock(productCode)) {
                    best = dc;
                }
            }
        }
        return best;
    }

    public AllocationResult processNextRequest() {
        ReplenishmentRequest r = requestManager.takeNext();
        if (r == null) {
            return null;
        }

        DistributionCentre dc = findBestCentre(r.getProductCode());
        if (dc == null) {
            unfulfilled.add(r);
            return new AllocationResult(r, "none", 0);
        }

        int amount = Math.min(r.getQuantityRemaining(), dc.getStock(r.getProductCode()));
        dc.removeStock(r.getProductCode(), amount);
        r.getStore().addStock(r.getProductCode(), amount);
        r.addFulfilled(amount);

        if (!r.isFulfilled()) {
            unfulfilled.add(r);
        }
        return new AllocationResult(r, dc.getName(), amount);
    }

    public ArrayList<ReplenishmentRequest> getUnfulfilled() {
        return unfulfilled;
    }

    public DistributionCentre getCentre(String id) {
        return centres.get(id);
    }

    public int receiveDelivery(String centreId, String productCode, int quantity) {
        DistributionCentre dc = centres.get(centreId);
        if (dc == null || quantity <= 0) {
            return 0;
        }
        dc.addStock(productCode, quantity);
        return requeueUnfulfilled(productCode);
    }

    private int requeueUnfulfilled(String productCode) {
        ArrayList<ReplenishmentRequest> waiting = new ArrayList<>();
        for (ReplenishmentRequest r : unfulfilled) {
            if (r.getProductCode().equals(productCode)) {
                waiting.add(r);
            }
        }
        unfulfilled.removeAll(waiting);
        for (ReplenishmentRequest r : waiting) {
            requestManager.addRequest(r);
        }
        return waiting.size();
    }

    public ArrayList<AllocationResult> processAllRequests() {
        ArrayList<AllocationResult> results = new ArrayList<>();
        while (!requestManager.isEmpty()) {
            results.add(processNextRequest());
        }
        return results;
    }

    public boolean cancelRequest(int requestId) {
        if (requestManager.cancel(requestId)) {
            return true;
        }
        for (int i = 0; i < unfulfilled.size(); i++) {
            if (unfulfilled.get(i).getId() == requestId) {
                unfulfilled.remove(i);
                return true;
            }
        }
        return false;
    }

    public ArrayList<Product> getProductsSortedByCode() {
        return SortUtil.mergeSort(new ArrayList<>(products.values()),
                Comparator.comparing(Product::getCode));
    }

    public Product findProductBinary(ArrayList<Product> sortedByCode, String code) {
        int low = 0;
        int high = sortedByCode.size() - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            int c = sortedByCode.get(mid).getCode().compareTo(code);
            if (c == 0) {
                return sortedByCode.get(mid);
            }
            if (c < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return null;
    }

    public int getTotalCentreStock(String productCode) {
        int total = 0;
        for (DistributionCentre dc : centres.values()) {
            total += dc.getStock(productCode);
        }
        return total;
    }

    public ArrayList<Product> rankProductsByCentreStock() {
        return SortUtil.mergeSort(new ArrayList<>(products.values()),
                (a, b) -> Integer.compare(getTotalCentreStock(b.getCode()),
                        getTotalCentreStock(a.getCode())));
    }

    public ArrayList<Store> rankStoresByRequirement() {
        HashMap<String, Integer> needed = new HashMap<>();
        for (ReplenishmentRequest r : requestManager.getAll()) {
            addNeed(needed, r);
        }
        for (ReplenishmentRequest r : unfulfilled) {
            addNeed(needed, r);
        }
        return SortUtil.mergeSort(new ArrayList<>(stores.values()),
                (a, b) -> Integer.compare(needed.getOrDefault(b.getId(), 0),
                        needed.getOrDefault(a.getId(), 0)));
    }

    private void addNeed(HashMap<String, Integer> needed, ReplenishmentRequest r) {
        String id = r.getStore().getId();
        needed.put(id, needed.getOrDefault(id, 0) + r.getQuantityRemaining());
    }

    public ArrayList<Product> searchProducts(String category, String supplier, String nameContains) {
        ArrayList<Product> result = new ArrayList<>();
        for (Product p : products.values()) {
            if (category != null && !p.getCategory().equalsIgnoreCase(category)) {
                continue;
            }
            if (supplier != null && !p.getSupplier().equalsIgnoreCase(supplier)) {
                continue;
            }
            if (nameContains != null
                    && !p.getName().toLowerCase().contains(nameContains.toLowerCase())) {
                continue;
            }
            result.add(p);
        }
        return result;
    }

    public ArrayList<Product> findInCategoryBelowThreshold(String category, String storeId, int threshold) {
        ArrayList<Product> result = new ArrayList<>();
        Store s = stores.get(storeId);
        if (s == null) {
            return result;
        }
        for (Product p : findByCategory(category)) {
            if (s.getStock(p.getCode()) < threshold) {
                result.add(p);
            }
        }
        return result;
    }

    public ArrayList<DistributionCentre> findCentresWithAtLeast(String productCode, int minQuantity) {
        ArrayList<DistributionCentre> result = new ArrayList<>();
        for (DistributionCentre dc : centres.values()) {
            if (dc.getStock(productCode) >= minQuantity) {
                result.add(dc);
            }
        }
        return result;
    }

    public ArrayList<Store> findStoresWithShortages() {
        ArrayList<Store> result = new ArrayList<>();
        for (Store s : stores.values()) {
            for (String code : s.getMinLevels().keySet()) {
                if (s.isBelowMinimum(code)) {
                    result.add(s);
                    break;
                }
            }
        }
        return result;
    }

    public int discontinueProduct(String productCode) {
        products.remove(productCode);
        int cancelled = 0;
        for (ReplenishmentRequest r : requestManager.getAll()) {
            if (r.getProductCode().equals(productCode)) {
                requestManager.cancel(r.getId());
                cancelled++;
            }
        }
        for (int i = unfulfilled.size() - 1; i >= 0; i--) {
            if (unfulfilled.get(i).getProductCode().equals(productCode)) {
                unfulfilled.remove(i);
                cancelled++;
            }
        }
        for (Store s : stores.values()) {
            s.clearProduct(productCode);
        }
        for (DistributionCentre dc : centres.values()) {
            dc.clearProduct(productCode);
        }
        return cancelled;
    }

    private String takeFromCentres(String productCode, int amount) {
        String source = null;
        int left = amount;
        while (left > 0) {
            DistributionCentre dc = findBestCentre(productCode);
            if (dc == null) {
                break;
            }
            int take = Math.min(left, dc.getStock(productCode));
            dc.removeStock(productCode, take);
            left -= take;
            if (source == null) {
                source = dc.getName();
            } else if (!source.equals(dc.getName())) {
                source = "several centres";
            }
        }
        return source == null ? "none" : source;
    }

    public ArrayList<AllocationResult> allocateBatch(String productCode, AllocationStrategy strategy) {
        ArrayList<ReplenishmentRequest> batch = new ArrayList<>();
        for (ReplenishmentRequest r : requestManager.getAll()) {
            if (r.getProductCode().equals(productCode)) {
                batch.add(r);
                requestManager.cancel(r.getId());
            }
        }
        ArrayList<AllocationResult> results = new ArrayList<>();
        if (batch.isEmpty()) {
            return results;
        }

        int[] amounts = strategy.allocate(batch, getTotalCentreStock(productCode));
        for (int i = 0; i < batch.size(); i++) {
            ReplenishmentRequest r = batch.get(i);
            String source = "none";
            if (amounts[i] > 0) {
                source = takeFromCentres(productCode, amounts[i]);
                r.getStore().addStock(productCode, amounts[i]);
                r.addFulfilled(amounts[i]);
            }
            if (!r.isFulfilled()) {
                unfulfilled.add(r);
            }
            results.add(new AllocationResult(r, source, amounts[i]));
        }
        return results;
    }

    public int escalateByDeadline(java.time.LocalDate today, int daysAhead) {
        int changed = 0;
        for (ReplenishmentRequest r : requestManager.getAll()) {
            long daysLeft = java.time.temporal.ChronoUnit.DAYS.between(today, r.getDeadline());
            if (daysLeft <= daysAhead && r.getPriority() > 1) {
                requestManager.changePriority(r.getId(), r.getPriority() - 1);
                changed++;
            }
        }
        return changed;
    }

    public int escalateForDemandSpikes(DemandAnalyser analyser, double factor) {
        HashMap<String, Boolean> spiking = new HashMap<>();
        int changed = 0;
        for (ReplenishmentRequest r : requestManager.getAll()) {
            boolean spike = spiking.computeIfAbsent(r.getProductCode(),
                    code -> analyser.hasDemandSpike(code, factor));
            if (spike && r.getPriority() > 1) {
                requestManager.changePriority(r.getId(), r.getPriority() - 1);
                changed++;
            }
        }
        return changed;
    }

    public ArrayList<ShortageWarning> findEmergingShortages(DemandAnalyser analyser,
                                                            java.time.LocalDate today, int windowDays, int coverDays) {
        HashMap<String, HashMap<String, Integer>> recent = analyser.recentUnits(today, windowDays);

        java.util.HashSet<String> open = new java.util.HashSet<>();
        for (ReplenishmentRequest r : requestManager.getAll()) {
            open.add(r.getStore().getId() + "|" + r.getProductCode());
        }
        for (ReplenishmentRequest r : unfulfilled) {
            open.add(r.getStore().getId() + "|" + r.getProductCode());
        }

        ArrayList<ShortageWarning> warnings = new ArrayList<>();
        for (Store s : stores.values()) {
            HashMap<String, Integer> perProduct = recent.get(s.getId());
            if (perProduct == null) {
                continue;
            }
            for (java.util.Map.Entry<String, Integer> e : perProduct.entrySet()) {
                String code = e.getKey();
                double daily = (double) e.getValue() / windowDays;
                int stock = s.getStock(code);
                double cover = stock / daily;
                if (!s.isBelowMinimum(code) && cover < coverDays
                        && !open.contains(s.getId() + "|" + code)) {
                    warnings.add(new ShortageWarning(s, code, stock, daily, cover));
                }
            }
        }
        return SortUtil.mergeSort(warnings, Comparator.comparingDouble(ShortageWarning::getDaysOfCover));
    }

    public ArrayList<ReplenishmentRequest> raiseEarlyRequests(ArrayList<ShortageWarning> warnings,
                                                              int targetDays, java.time.LocalDate today) {
        ArrayList<ReplenishmentRequest> raised = new ArrayList<>();
        for (ShortageWarning w : warnings) {
            int wanted = (int) Math.ceil(w.getDailyDemand() * targetDays);
            int quantity = wanted - w.getStock();
            if (quantity <= 0) {
                continue;
            }
            int priority = w.getDaysOfCover() < 1 ? 1 : (w.getDaysOfCover() < 2 ? 2 : 3);
            int days = Math.max(1, (int) Math.floor(w.getDaysOfCover()));
            ReplenishmentRequest r = new ReplenishmentRequest(w.getStore(), w.getProductCode(),
                    quantity, w.getStock(), priority, wanted, today.plusDays(days));
            requestManager.addRequest(r);
            raised.add(r);
        }
        return raised;
    }

    public boolean isAvailable(String productCode) {
        return products.containsKey(productCode) && getTotalCentreStock(productCode) > 0;
    }

    public boolean updateStock(String locationId, String productCode, int newLevel) {
        if (newLevel < 0 || !products.containsKey(productCode)) {
            return false;
        }
        StockLocation location = stores.get(locationId);
        if (location == null) {
            location = centres.get(locationId);
        }
        if (location == null) {
            return false;
        }
        location.setStock(productCode, newLevel);
        return true;
    }

    public ArrayList<Product> findProductsBelowCentreThreshold(int threshold) {
        ArrayList<Product> result = new ArrayList<>();
        for (Product p : products.values()) {
            if (getTotalCentreStock(p.getCode()) < threshold) {
                result.add(p);
            }
        }
        return result;
    }

    public java.util.Collection<Product> getAllProducts() { return products.values(); }

    public java.util.Collection<Store> getAllStores() { return stores.values(); }

    public java.util.Collection<DistributionCentre> getAllCentres() { return centres.values(); }
}