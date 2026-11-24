import java.util.HashMap;

public class Store {
    private String id;
    private String name;
    private HashMap<String, Integer> stock = new HashMap<>();
    private HashMap<String, Integer> minLevels = new HashMap<>();

    public Store(String id, String name) {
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

    public void setMinLevel(String productCode, int level) {
        minLevels.put(productCode, level);
    }

    public int getMinLevel(String productCode) {
        return minLevels.getOrDefault(productCode, 0);
    }

    public boolean isBelowMinimum(String productCode) {
        return getStock(productCode) < getMinLevel(productCode);
    }

    public boolean removeStock(String productCode, int quantity) {
        int current = getStock(productCode);
        if (quantity > current) {
            return false;
        }
        stock.put(productCode, current - quantity);
        return true;
    }

    public HashMap<String, Integer> getMinLevels() { return minLevels; }
}