import java.util.ArrayList;
import java.util.Comparator;

public class RequestManager {
    public static final Comparator<ReplenishmentRequest> ORDER =
            Comparator.comparingInt(ReplenishmentRequest::getPriority)
                    .thenComparing(ReplenishmentRequest::getDeadline)
                    .thenComparing(ReplenishmentRequest::getRequestedAt)
                    .thenComparingInt(ReplenishmentRequest::getId);

    private final IndexedRequestQueue queue = new IndexedRequestQueue(ORDER);

    public void addRequest(ReplenishmentRequest r) { queue.add(r); }

    public ReplenishmentRequest peekNext() { return queue.peek(); }

    public ReplenishmentRequest takeNext() { return queue.poll(); }

    public int size() { return queue.size(); }

    public boolean isEmpty() { return queue.isEmpty(); }

    public ArrayList<ReplenishmentRequest> getAll() { return queue.toList(); }

    public boolean cancel(int requestId) { return queue.remove(requestId); }

    public boolean changePriority(int requestId, int newPriority) {
        ReplenishmentRequest r = queue.get(requestId);
        if (r == null) {
            return false;
        }
        r.setPriority(newPriority);
        return queue.update(requestId);
    }
}