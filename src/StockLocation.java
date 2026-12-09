import java.util.HashMap;

public abstract class StockLocation {
    private final String id;
    private final String name;
    private final HashMap<String, Integer> stock = new HashMap<>();

    public StockLocation(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() { return id; }
    public String getName() { return name; }

    public int getStock(String productCode) {
        return stock.getOrDefault(productCode, 0);
    }

    public void addStock(String productCode, int quantity) {
        stock.put(productCode, getStock(productCode) + quantity);
    }

    public boolean removeStock(String productCode, int quantity) {
        int current = getStock(productCode);
        if (quantity > current) {
            return false;
        }
        stock.put(productCode, current - quantity);
        return true;
    }

    public void clearProduct(String productCode) {
        stock.remove(productCode);
    }

    public void setStock(String productCode, int quantity) {
        if (quantity <= 0) {
            stock.remove(productCode);
        } else {
            stock.put(productCode, quantity);
        }
    }

    public HashMap<String, Integer> getAllStock() { return stock; }
}