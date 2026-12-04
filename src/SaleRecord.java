import java.time.LocalDate;

public class SaleRecord {
    private final String storeId;
    private final String productCode;
    private final int quantity;
    private final LocalDate date;

    public SaleRecord(String storeId, String productCode, int quantity, LocalDate date) {
        this.storeId = storeId;
        this.productCode = productCode;
        this.quantity = quantity;
        this.date = date;
    }

    public String getStoreId() { return storeId; }
    public String getProductCode() { return productCode; }
    public int getQuantity() { return quantity; }
    public LocalDate getDate() { return date; }
}