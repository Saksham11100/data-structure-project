import java.util.ArrayList;

public class ProportionalStrategy implements AllocationStrategy {

    @Override
    public String getName() { return "Proportional share"; }

    @Override
    public int[] allocate(ArrayList<ReplenishmentRequest> requests, int available) {
        int[] amounts = new int[requests.size()];
        long total = 0;
        for (ReplenishmentRequest r : requests) {
            total += r.getQuantityRemaining();
        }

        if (total <= available) {
            for (int i = 0; i < amounts.length; i++) {
                amounts[i] = requests.get(i).getQuantityRemaining();
            }
            return amounts;
        }

        int given = 0;
        for (int i = 0; i < amounts.length; i++) {
            amounts[i] = (int) ((long) requests.get(i).getQuantityRemaining() * available / total);
            given += amounts[i];
        }

        AllocationUtil.giveLeftover(requests, AllocationUtil.priorityOrder(requests),
                amounts, available - given);
        return amounts;
    }
}