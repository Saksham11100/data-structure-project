import java.time.LocalDate;
import java.time.LocalDateTime;

public class ReplenishmentRequest {
    private static int nextId = 1;

    private int id;
    private Store store;
    private String productCode;
    private int quantityRequired;
    private int currentStock;
    private int priority;
    private LocalDateTime requestedAt;
    private int expectedDemand;
    private LocalDate deadline;
    private int quantityFulfilled = 0;

    public ReplenishmentRequest(Store store, String productCode, int quantityRequired,
                                int currentStock, int priority, int expectedDemand,
                                LocalDate deadline) {
        this.id = nextId++;
        this.store = store;
        this.productCode = productCode;
        this.quantityRequired = quantityRequired;
        this.currentStock = currentStock;
        this.priority = priority;
        this.expectedDemand = expectedDemand;
        this.deadline = deadline;
        this.requestedAt = LocalDateTime.now();
    }

    public int getId() { return id; }
    public Store getStore() { return store; }
    public String getProductCode() { return productCode; }
    public int getQuantityRequired() { return quantityRequired; }
    public int getCurrentStock() { return currentStock; }
    public int getPriority() { return priority; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public int getExpectedDemand() { return expectedDemand; }
    public LocalDate getDeadline() { return deadline; }
    public int getQuantityRemaining() { return quantityRequired - quantityFulfilled; }
    public void addFulfilled(int amount) { quantityFulfilled += amount; }
    public boolean isFulfilled() { return quantityFulfilled >= quantityRequired; }
    public void setPriority(int priority) { this.priority = priority; }


    @Override
    public String toString() {
        return "Request " + id + ": " + store.getName() + " needs " + quantityRequired
                + " x " + productCode + " (priority " + priority + ", by " + deadline + ")";
    }
}
