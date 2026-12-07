import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;

public class IndexedRequestQueue {
    private final ArrayList<ReplenishmentRequest> heap = new ArrayList<>();
    private final HashMap<Integer, Integer> position = new HashMap<>();
    private final Comparator<ReplenishmentRequest> order;

    public IndexedRequestQueue(Comparator<ReplenishmentRequest> order) {
        this.order = order;
    }

    public int size() { return heap.size(); }

    public boolean isEmpty() { return heap.isEmpty(); }

    public ReplenishmentRequest peek() { return heap.isEmpty() ? null : heap.get(0); }

    public boolean contains(int requestId) { return position.containsKey(requestId); }

    public ArrayList<ReplenishmentRequest> toList() { return new ArrayList<>(heap); }

    public void add(ReplenishmentRequest r) {
        if (position.containsKey(r.getId())) {
            return;
        }
        heap.add(r);
        int i = heap.size() - 1;
        position.put(r.getId(), i);
        siftUp(i);
    }

    public ReplenishmentRequest poll() {
        if (heap.isEmpty()) {
            return null;
        }
        ReplenishmentRequest top = heap.get(0);
        removeAt(0);
        return top;
    }

    public boolean remove(int requestId) {
        Integer i = position.get(requestId);
        if (i == null) {
            return false;
        }
        removeAt(i);
        return true;
    }

    private void removeAt(int i) {
        int last = heap.size() - 1;
        ReplenishmentRequest removed = heap.get(i);
        position.remove(removed.getId());
        if (i == last) {
            heap.remove(last);
            return;
        }
        ReplenishmentRequest moved = heap.remove(last);
        heap.set(i, moved);
        position.put(moved.getId(), i);
        siftDown(i);
        siftUp(position.get(moved.getId()));
    }

    private void siftUp(int i) {
        while (i > 0) {
            int parent = (i - 1) / 2;
            if (order.compare(heap.get(i), heap.get(parent)) >= 0) {
                break;
            }
            swap(i, parent);
            i = parent;
        }
    }

    private void siftDown(int i) {
        int n = heap.size();
        while (true) {
            int left = 2 * i + 1;
            int right = left + 1;
            int smallest = i;
            if (left < n && order.compare(heap.get(left), heap.get(smallest)) < 0) {
                smallest = left;
            }
            if (right < n && order.compare(heap.get(right), heap.get(smallest)) < 0) {
                smallest = right;
            }
            if (smallest == i) {
                break;
            }
            swap(i, smallest);
            i = smallest;
        }
    }

    private void swap(int a, int b) {
        ReplenishmentRequest x = heap.get(a);
        ReplenishmentRequest y = heap.get(b);
        heap.set(a, y);
        heap.set(b, x);
        position.put(y.getId(), a);
        position.put(x.getId(), b);
    }

    public ReplenishmentRequest get(int requestId) {
        Integer i = position.get(requestId);
        return i == null ? null : heap.get(i);
    }

    public boolean update(int requestId) {
        Integer i = position.get(requestId);
        if (i == null) {
            return false;
        }
        ReplenishmentRequest r = heap.get(i);
        siftDown(i);
        siftUp(position.get(r.getId()));
        return true;
    }
}