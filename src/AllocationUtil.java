import java.util.ArrayList;

public class AllocationUtil {

    public static ArrayList<Integer> priorityOrder(ArrayList<ReplenishmentRequest> requests) {
        ArrayList<Integer> order = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            order.add(i);
        }
        return SortUtil.mergeSort(order, (a, b) -> {
            ReplenishmentRequest x = requests.get(a);
            ReplenishmentRequest y = requests.get(b);
            int c = Integer.compare(x.getPriority(), y.getPriority());
            if (c != 0) {
                return c;
            }
            c = x.getDeadline().compareTo(y.getDeadline());
            if (c != 0) {
                return c;
            }
            return x.getRequestedAt().compareTo(y.getRequestedAt());
        });
    }

    public static void giveLeftover(ArrayList<ReplenishmentRequest> requests,
                                    ArrayList<Integer> order, int[] amounts, int leftover) {
        for (int i : order) {
            if (leftover == 0) {
                break;
            }
            int room = requests.get(i).getQuantityRemaining() - amounts[i];
            int extra = Math.min(room, leftover);
            amounts[i] += extra;
            leftover -= extra;
        }
    }
}