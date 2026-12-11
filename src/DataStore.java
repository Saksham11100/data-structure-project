import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DataStore {

    private static final String PRODUCTS = "products.csv";
    private static final String LOCATIONS = "locations.csv";
    private static final String STOCK = "stock.csv";
    private static final String MIN_LEVELS = "minlevels.csv";

    public static void save(InventoryManager im, Path folder) throws IOException {
        Files.createDirectories(folder);

        List<String> products = new ArrayList<>();
        for (Product p : im.getAllProducts()) {
            products.add(row(p.getCode(), p.getName(), p.getCategory(), p.getSupplier()));
        }

        List<String> locations = new ArrayList<>();
        List<String> stock = new ArrayList<>();
        List<String> minLevels = new ArrayList<>();

        for (DistributionCentre dc : im.getAllCentres()) {
            locations.add(row("CENTRE", dc.getId(), dc.getName()));
            addStockRows(stock, dc);
        }
        for (Store s : im.getAllStores()) {
            locations.add(row("STORE", s.getId(), s.getName()));
            addStockRows(stock, s);
            for (Map.Entry<String, Integer> e : s.getMinLevels().entrySet()) {
                minLevels.add(row(s.getId(), e.getKey(), String.valueOf(e.getValue())));
            }
        }

        write(folder.resolve(PRODUCTS), products);
        write(folder.resolve(LOCATIONS), locations);
        write(folder.resolve(STOCK), stock);
        write(folder.resolve(MIN_LEVELS), minLevels);
    }

    public static InventoryManager load(Path folder) throws IOException {
        InventoryManager im = new InventoryManager();

        for (String[] f : read(folder.resolve(PRODUCTS))) {
            im.addProduct(new Product(f[0], f[1], f[2], f[3]));
        }
        for (String[] f : read(folder.resolve(LOCATIONS))) {
            if (f[0].equals("CENTRE")) {
                im.addCentre(new DistributionCentre(f[1], f[2]));
            } else {
                im.addStore(new Store(f[1], f[2]));
            }
        }
        for (String[] f : read(folder.resolve(STOCK))) {
            StockLocation loc = findLocation(im, f[0]);
            if (loc != null) {
                loc.setStock(f[1], Integer.parseInt(f[2]));
            }
        }
        for (String[] f : read(folder.resolve(MIN_LEVELS))) {
            StockLocation loc = findLocation(im, f[0]);
            if (loc instanceof Store) {
                ((Store) loc).setMinLevel(f[1], Integer.parseInt(f[2]));
            }
        }
        return im;
    }

    private static void addStockRows(List<String> rows, StockLocation loc) {
        for (Map.Entry<String, Integer> e : loc.getAllStock().entrySet()) {
            rows.add(row(loc.getId(), e.getKey(), String.valueOf(e.getValue())));
        }
    }

    private static StockLocation findLocation(InventoryManager im, String id) {
        for (DistributionCentre dc : im.getAllCentres()) {
            if (dc.getId().equals(id)) return dc;
        }
        for (Store s : im.getAllStores()) {
            if (s.getId().equals(id)) return s;
        }
        return null;
    }

    private static String row(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(fields[i].replace(',', ' '));
        }
        return sb.toString();
    }

    private static void write(Path file, List<String> lines) throws IOException {
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    private static List<String[]> read(Path file) throws IOException {
        List<String[]> rows = new ArrayList<>();
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (!line.isBlank()) {
                rows.add(line.split(",", -1));
            }
        }
        return rows;
    }
}