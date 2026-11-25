public class AllocationResult {
    private ReplenishmentRequest request;
    private String centreName;
    private int quantityAllocated;

    public AllocationResult(ReplenishmentRequest request, String centreName, int quantityAllocated) {
        this.request = request;
        this.centreName = centreName;
        this.quantityAllocated = quantityAllocated;
    }

    public ReplenishmentRequest getRequest() { return request; }
    public String getCentreName() { return centreName; }
    public int getQuantityAllocated() { return quantityAllocated; }

    @Override
    public String toString() {
        return "Allocated " + quantityAllocated + " of " + request.getProductCode()
                + " to " + request.getStore().getName() + " from " + centreName
                + " (remaining: " + request.getQuantityRemaining() + ")";
    }
}