import java.util.ArrayList;
import java.util.HashMap;

public class InventoryManager {
    private HashMap<String, Product> products = new HashMap<>();
    private HashMap<String, Store> stores = new HashMap<>();
    private HashMap<String, DistributionCentre> centres = new HashMap<>();
    private RequestManager requestManager = new RequestManager();
    private ArrayList<ReplenishmentRequest> unfulfilled = new ArrayList<>();

    public void addProduct(Product p) { products.put(p.getCode(), p); }
    public void removeProduct(String code) { products.remove(code); }
    public void addStore(Store s) { stores.put(s.getId(), s); }
    public void removeStore(String id) { stores.remove(id); }
    public void addCentre(DistributionCentre dc) { centres.put(dc.getId(), dc); }

    public Product findProduct(String code) { return products.get(code); }
    public Store getStore(String id) { return stores.get(id); }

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

    public RequestManager getRequestManager() { return requestManager; }

    public Store getStoreById(String id) { return stores.get(id); }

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
            unfulfilled.add(r);          // nothing in stock anywhere
            return new AllocationResult(r, "none", 0);
        }

        int amount = Math.min(r.getQuantityRemaining(), dc.getStock(r.getProductCode()));
        dc.removeStock(r.getProductCode(), amount);
        r.getStore().addStock(r.getProductCode(), amount);
        r.addFulfilled(amount);

        if (!r.isFulfilled()) {
            unfulfilled.add(r);          // partly met, keep for later
        }
        return new AllocationResult(r, dc.getName(), amount);
    }

    public ArrayList<ReplenishmentRequest> getUnfulfilled() { return unfulfilled; }
}