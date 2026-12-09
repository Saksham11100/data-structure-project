import java.util.ArrayList;
import java.util.HashMap;

public class ReservedStockStrategy implements AllocationStrategy {
    private final double urgentShare;
    private final WeightedScoreStrategy scorer;

    public ReservedStockStrategy() {
        this(0.6, new HashMap<>());
    }

    public ReservedStockStrategy(double urgentShare, HashMap<String, Integer> historicalDemand) {
        this.urgentShare = Math.max(0.0, Math.min(1.0, urgentShare));
        this.scorer = new WeightedScoreStrategy(historicalDemand);
    }

    @Override
    public String getName() { return "Reserved for urgent"; }

    @Override
    public void setToday(java.time.LocalDate today) { scorer.setToday(today); }

    @Override
    public int[] allocate(ArrayList<ReplenishmentRequest> requests, int available) {
        int n = requests.size();
        double[] score = scorer.scores(requests);
        int[] need = new int[n];
        int[] urgentNeed = new int[n];
        double[] urgentWeight = new double[n];
        for (int i = 0; i < n; i++) {
            need[i] = requests.get(i).getQuantityRemaining();
            if (requests.get(i).getPriority() == 1) {
                urgentNeed[i] = need[i];
                urgentWeight[i] = score[i];
            }
        }

        int reserve = (int) (available * urgentShare);
        int[] first = AllocationUtil.shareByWeight(urgentWeight, urgentNeed, reserve);

        int used = 0;
        int[] remainingNeed = new int[n];
        for (int i = 0; i < n; i++) {
            used += first[i];
            remainingNeed[i] = need[i] - first[i];
        }
        int[] second = AllocationUtil.shareByWeight(score, remainingNeed, available - used);

        int[] amounts = new int[n];
        for (int i = 0; i < n; i++) {
            amounts[i] = first[i] + second[i];
        }
        return amounts;
    }
}