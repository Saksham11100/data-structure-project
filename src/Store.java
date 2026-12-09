import java.util.HashMap;

public class Store extends StockLocation {
    private final HashMap<String, Integer> minLevels = new HashMap<>();

    public Store(String id, String name) {
        super(id, name);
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

    public HashMap<String, Integer> getMinLevels() { return minLevels; }

    @Override
    public void clearProduct(String productCode) {
        super.clearProduct(productCode);
        minLevels.remove(productCode);
    }
}