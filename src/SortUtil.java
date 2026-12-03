import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SortUtil {
    public static <T> ArrayList<T> mergeSort(List<T> items, Comparator<T> cmp) {
        if (items.size() <= 1) {
            return new ArrayList<>(items);
        }
        int mid = items.size() / 2;
        ArrayList<T> left = mergeSort(items.subList(0, mid), cmp);
        ArrayList<T> right = mergeSort(items.subList(mid, items.size()), cmp);
        return merge(left, right, cmp);
    }

    private static <T> ArrayList<T> merge(List<T> left, List<T> right, Comparator<T> cmp) {
        ArrayList<T> result = new ArrayList<>(left.size() + right.size());
        int i = 0;
        int j = 0;
        while (i < left.size() && j < right.size()) {
            if (cmp.compare(left.get(i), right.get(j)) <= 0) {
                result.add(left.get(i++));
            } else {
                result.add(right.get(j++));
            }
        }
        while (i < left.size()) {
            result.add(left.get(i++));
        }
        while (j < right.size()) {
            result.add(right.get(j++));
        }
        return result;
    }

    public static <T> ArrayList<T> insertionSort(List<T> items, Comparator<T> cmp) {
        ArrayList<T> result = new ArrayList<>(items);
        for (int i = 1; i < result.size(); i++) {
            T key = result.get(i);
            int j = i - 1;
            while (j >= 0 && cmp.compare(result.get(j), key) > 0) {
                result.set(j + 1, result.get(j));
                j--;
            }
            result.set(j + 1, key);
        }
        return result;
    }
}