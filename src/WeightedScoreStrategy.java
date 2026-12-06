import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;

public class WeightedScoreStrategy implements AllocationStrategy {
    private static final double W_PRIORITY = 0.35;
    private static final double W_DEADLINE = 0.25;
    private static final double W_DEMAND = 0.15;
    private static final double W_HISTORY = 0.10;
    private static final double W_SHORTAGE = 0.15;

    private final HashMap<String, Integer> historicalDemand;

    public WeightedScoreStrategy() {
        this(new HashMap<>());
    }

    public WeightedScoreStrategy(HashMap<String, Integer> historicalDemand) {
        this.historicalDemand = historicalDemand;
    }

    @Override
    public String getName() { return "Weighted score"; }

    public double[] scores(ArrayList<ReplenishmentRequest> requests) {
        int maxDemand = 0;
        int maxHistory = 0;
        for (ReplenishmentRequest r : requests) {
            maxDemand = Math.max(maxDemand, r.getExpectedDemand());
            maxHistory = Math.max(maxHistory, historicalDemand.getOrDefault(r.getStore().getId(), 0));
        }

        double[] scores = new double[requests.size()];
        for (int i = 0; i < requests.size(); i++) {
            ReplenishmentRequest r = requests.get(i);

            double priorityPart = (4 - r.getPriority()) / 3.0;
            long days = Math.max(0, ChronoUnit.DAYS.between(LocalDate.now(), r.getDeadline()));
            double deadlinePart = 1.0 / (1 + days);
            double demandPart = maxDemand == 0 ? 0 : (double) r.getExpectedDemand() / maxDemand;
            int history = historicalDemand.getOrDefault(r.getStore().getId(), 0);
            double historyPart = maxHistory == 0 ? 0 : (double) history / maxHistory;
            int denominator = r.getCurrentStock() + r.getQuantityRemaining();
            double shortagePart = denominator == 0 ? 0 : (double) r.getQuantityRemaining() / denominator;

            scores[i] = W_PRIORITY * priorityPart + W_DEADLINE * deadlinePart
                    + W_DEMAND * demandPart + W_HISTORY * historyPart + W_SHORTAGE * shortagePart;
        }
        return scores;
    }

    @Override
    public int[] allocate(ArrayList<ReplenishmentRequest> requests, int available) {
        int n = requests.size();
        int[] amounts = new int[n];
        double[] score = scores(requests);

        double totalWeight = 0;
        for (int i = 0; i < n; i++) {
            totalWeight += score[i] * requests.get(i).getQuantityRemaining();
        }
        int given = 0;
        if (totalWeight > 0) {
            for (int i = 0; i < n; i++) {
                int need = requests.get(i).getQuantityRemaining();
                double share = available * (score[i] * need) / totalWeight;
                amounts[i] = Math.min(need, (int) share);
                given += amounts[i];
            }
        }

        ArrayList<Integer> order = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            order.add(i);
        }
        ArrayList<Integer> ranked = SortUtil.mergeSort(order, (a, b) -> Double.compare(score[b], score[a]));
        AllocationUtil.giveLeftover(requests, ranked, amounts, available - given);
        return amounts;
    }
}