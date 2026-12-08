public class ShortageWarning {
    private final Store store;
    private final String productCode;
    private final int stock;
    private final double dailyDemand;
    private final double daysOfCover;

    public ShortageWarning(Store store, String productCode, int stock,
                           double dailyDemand, double daysOfCover) {
        this.store = store;
        this.productCode = productCode;
        this.stock = stock;
        this.dailyDemand = dailyDemand;
        this.daysOfCover = daysOfCover;
    }

    public Store getStore() { return store; }
    public String getProductCode() { return productCode; }
    public int getStock() { return stock; }
    public double getDailyDemand() { return dailyDemand; }
    public double getDaysOfCover() { return daysOfCover; }

    @Override
    public String toString() {
        return store.getName() + " may run out of " + productCode + " in "
                + String.format("%.1f", daysOfCover) + " days (stock " + stock
                + ", selling " + String.format("%.1f", dailyDemand) + " a day)";
    }
}