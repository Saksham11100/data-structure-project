import java.util.ArrayList;

public class GreedyPriorityStrategy implements AllocationStrategy {

    @Override
    public String getName() { return "Greedy by priority"; }

    @Override
    public int[] allocate(ArrayList<ReplenishmentRequest> requests, int available) {
        int[] amounts = new int[requests.size()];
        AllocationUtil.giveLeftover(requests, AllocationUtil.priorityOrder(requests), amounts, available);
        return amounts;
    }
}