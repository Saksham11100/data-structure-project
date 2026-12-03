import java.util.ArrayList;
import java.util.Comparator;
import java.util.PriorityQueue;

public class RequestManager {
    private PriorityQueue<ReplenishmentRequest> queue = new PriorityQueue<>(
            Comparator.comparingInt(ReplenishmentRequest::getPriority)
                    .thenComparing(ReplenishmentRequest::getDeadline)
                    .thenComparing(ReplenishmentRequest::getRequestedAt));

    public void addRequest(ReplenishmentRequest r) { queue.add(r); }

    public ReplenishmentRequest peekNext() { return queue.peek(); }

    public ReplenishmentRequest takeNext() { return queue.poll(); }

    public int size() { return queue.size(); }

    public boolean isEmpty() { return queue.isEmpty(); }

    public ArrayList<ReplenishmentRequest> getAll() { return new ArrayList<>(queue); }

    public boolean cancel(int requestId) {
        for (ReplenishmentRequest r : queue) {
            if (r.getId() == requestId) {
                queue.remove(r);
                return true;
            }
        }
        return false;
    }
}
