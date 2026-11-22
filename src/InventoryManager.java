import java.util.ArrayList;
import java.util.HashMap;

public class InventoryManager {
    private HashMap<String, Product> products = new HashMap<>();
    private HashMap<String, Store> stores = new HashMap<>();
    private HashMap<String, DistributionCentre> centres = new HashMap<>();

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
}