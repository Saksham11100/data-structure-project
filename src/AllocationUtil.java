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
            c = x.getRequestedAt().compareTo(y.getRequestedAt());
            if (c != 0) {
                return c;
            }
            return Integer.compare(x.getId(), y.getId());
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

    public static int[] shareByWeight(double[] weight, int[] need, int available) {
        int n = need.length;
        int[] amounts = new int[n];
        double total = 0;
        for (int i = 0; i < n; i++) {
            total += weight[i] * need[i];
        }
        int given = 0;
        if (total > 0) {
            for (int i = 0; i < n; i++) {
                double share = available * (weight[i] * need[i]) / total;
                amounts[i] = Math.min(need[i], (int) share);
                given += amounts[i];
            }
        }
        ArrayList<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            order.add(i);
        }
        ArrayList<Integer> ranked = SortUtil.mergeSort(order, (a, b) -> Double.compare(weight[b], weight[a]));
        int leftover = available - given;
        for (int i : ranked) {
            if (leftover == 0) {
                break;
            }
            int extra = Math.min(need[i] - amounts[i], leftover);
            amounts[i] += extra;
            leftover -= extra;
        }
        return amounts;
    }
}