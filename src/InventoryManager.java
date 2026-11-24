import java.util.ArrayList;
import java.util.HashMap;

public class InventoryManager {
    private HashMap<String, Product> products = new HashMap<>();
    private HashMap<String, Store> stores = new HashMap<>();
    private HashMap<String, DistributionCentre> centres = new HashMap<>();
    private RequestManager requestManager = new RequestManager();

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
}