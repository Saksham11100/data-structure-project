import java.util.ArrayList;

public class StrategyEvaluator {

    public static int total(int[] amounts) {
        int sum = 0;
        for (int a : amounts) {
            sum += a;
        }
        return sum;
    }

    public static double urgentFill(ArrayList<ReplenishmentRequest> requests, int[] amounts) {
        long met = 0;
        long needed = 0;
        for (int i = 0; i < requests.size(); i++) {
            if (requests.get(i).getPriority() == 1) {
                met += amounts[i];
                needed += requests.get(i).getQuantityRemaining();
            }
        }
        return needed == 0 ? 1.0 : (double) met / needed;
    }

    public static int fullyMet(ArrayList<ReplenishmentRequest> requests, int[] amounts) {
        int count = 0;
        for (int i = 0; i < requests.size(); i++) {
            if (amounts[i] >= requests.get(i).getQuantityRemaining()) {
                count++;
            }
        }
        return count;
    }

    public static double lowestFill(ArrayList<ReplenishmentRequest> requests, int[] amounts) {
        double lowest = 1.0;
        for (int i = 0; i < requests.size(); i++) {
            lowest = Math.min(lowest, fill(requests.get(i), amounts[i]));
        }
        return lowest;
    }

    public static double jainIndex(ArrayList<ReplenishmentRequest> requests, int[] amounts) {
        double sum = 0;
        double sumSquares = 0;
        for (int i = 0; i < requests.size(); i++) {
            double x = fill(requests.get(i), amounts[i]);
            sum += x;
            sumSquares += x * x;
        }
        if (sumSquares == 0) {
            return 0;
        }
        return sum * sum / (requests.size() * sumSquares);
    }

    private static double fill(ReplenishmentRequest r, int amount) {
        int need = r.getQuantityRemaining();
        return need == 0 ? 1.0 : (double) amount / need;
    }
}