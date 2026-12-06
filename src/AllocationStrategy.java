import java.util.ArrayList;

public interface AllocationStrategy {
    String getName();

    int[] allocate(ArrayList<ReplenishmentRequest> requests, int available);
}