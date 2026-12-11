import javax.swing.*;
import javax.swing.table.*;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

public class    StockApp extends JFrame {
    private static final String[] STRATEGY_NAMES = {
            "Greedy by priority", "Proportional share", "Weighted score", "Reserved for urgent"};
    private static final String[] REQUEST_COLUMNS = {
            "Request", "Store", "Product", "Priority", "Needed", "Remaining", "Deadline"};
    private static final int LOW_DEMAND_UNITS = 50;
    private static final int HIGH_DAILY_UNITS = 25;
    private static final double SPIKE_FACTOR = 1.5;
    private static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 12);

    private InventoryManager im = new InventoryManager();
    private final DemandAnalyser demand = new DemandAnalyser();

    private final JTextArea logArea = new JTextArea(6, 80);

    private final DefaultTableModel productModel =
            tableModel("Code", "Name", "Category", "Supplier", "Centre stock", "Available");
    private final JTable productTable = new JTable(productModel);
    private final JTable networkTable = new JTable();

    private final DefaultTableModel pendingModel = tableModel(REQUEST_COLUMNS);
    private final DefaultTableModel unfulfilledModel = tableModel(REQUEST_COLUMNS);
    private final JTable pendingTable = new JTable(pendingModel);
    private final JTable unfulfilledTable = new JTable(unfulfilledModel);
    private final JComboBox<String> strategyBox = new JComboBox<>(STRATEGY_NAMES);
    private final JSpinner deadlineDays = new JSpinner(new SpinnerNumberModel(3, 1, 30, 1));

    private final JTextArea demandArea = new JTextArea();

    private final JTextField compareProduct = new JTextField(8);
    private final JTextField compareStock = new JTextField(8);
    private final JTextArea compareArea = new JTextArea();

    private final BarChart stockChart = new BarChart();
    private final BarChart strategyChart = new BarChart();
    private final JTextField chartProduct = new JTextField("P001", 6);
    private final JTextField chartStock = new JTextField(5);
    private final JComboBox<String> chartMetric = new JComboBox<>(new String[]{
            "Urgent fill %", "Lowest fill %", "Fully met requests", "Jain fairness x100"});

    private final JSpinner supplySpinner = new JSpinner(new SpinnerNumberModel(70, 50, 100, 5));
    private final JCheckBox earlyBox = new JCheckBox("Early warning on", true);
    private final DefaultTableModel simModel = tableModel(
            "Strategy", "Fill rate", "Days with unmet demand", "Requests raised", "Fully met");

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {

        }
        SwingUtilities.invokeLater(() -> new StockApp().setVisible(true));
    }

    public StockApp() {
        super("Retail Distribution and Stock Optimisation System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setJMenuBar(buildMenu());

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Products", buildProductsTab());
        tabs.addTab("Network and stock", buildNetworkTab());
        tabs.addTab("Requests", buildRequestsTab());
        tabs.addTab("Demand", buildDemandTab());
        tabs.addTab("Compare strategies", buildCompareTab());
        tabs.addTab("Simulation", buildSimulationTab());
        tabs.addTab("Charts", buildChartsTab());

        logArea.setEditable(false);
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Activity log"));

        setLayout(new BorderLayout());
        add(tabs, BorderLayout.CENTER);
        add(logScroll, BorderLayout.SOUTH);
        setSize(1150, 780);
        setLocationRelativeTo(null);
        refreshAll();
        log("Ready. Use File > Load demo data to start with sample data, or add your own products, stores and centres.");
    }


    private JMenuBar buildMenu() {
        JMenuBar bar = new JMenuBar();
        JMenu file = new JMenu("File");

        JMenuItem demo = new JMenuItem("Load demo data");
        demo.addActionListener(e -> loadDemoData());

        JMenuItem save = new JMenuItem("Save data");
        save.addActionListener(e -> {
            try {
                DataStore.save(im, java.nio.file.Paths.get("data"));
                log("Saved data to the data folder.");
            } catch (java.io.IOException ex) {
                JOptionPane.showMessageDialog(this, "Could not save: " + ex.getMessage());
            }
        });

        JMenuItem load = new JMenuItem("Load data");
        load.addActionListener(e -> {
            try {
                im = DataStore.load(java.nio.file.Paths.get("data"));
                refreshAll();
                log("Loaded data from the data folder.");
            } catch (java.io.IOException ex) {
                JOptionPane.showMessageDialog(this, "Could not load: " + ex.getMessage());
            }
        });

        JMenuItem exit = new JMenuItem("Exit");
        exit.addActionListener(e -> System.exit(0));

        file.add(demo);
        file.addSeparator();
        file.add(save);
        file.add(load);
        file.addSeparator();
        file.add(exit);
        bar.add(file);
        return bar;
    }

    private JPanel buildProductsTab() {
        JTextField category = new JTextField(10);
        JTextField supplier = new JTextField(10);
        JTextField name = new JTextField(10);

        JButton search = new JButton("Search");
        search.addActionListener(e -> {
            ArrayList<Product> found = im.searchProducts(emptyToNull(category.getText()),
                    emptyToNull(supplier.getText()), emptyToNull(name.getText()));
            showProducts(found);
            log("Search found " + found.size() + " product(s).");
        });
        JButton showAll = new JButton("Show all");
        showAll.addActionListener(e -> {
            category.setText("");
            supplier.setText("");
            name.setText("");
            refreshProducts();
        });

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Category"));
        top.add(category);
        top.add(new JLabel("Supplier"));
        top.add(supplier);
        top.add(new JLabel("Name contains"));
        top.add(name);
        top.add(search);
        top.add(showAll);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT));
        bottom.add(button("Add product...", this::addProduct));
        bottom.add(button("Remove selected product", this::removeSelectedProduct));

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(productTable), BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildNetworkTab() {
        networkTable.setDefaultRenderer(Object.class, new LowStockRenderer());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(button("Add store...", this::addStore));
        buttons.add(button("Add centre...", this::addCentre));
        buttons.add(button("Add stock...", this::addStock));
        buttons.add(button("Set minimum level...", this::setMinLevel));
        buttons.add(button("Remove selected store", this::removeSelectedStore));

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel("  Stock levels. Stores show stock / minimum level; red means below the minimum."),
                BorderLayout.NORTH);
        panel.add(new JScrollPane(networkTable), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildRequestsTab() {
        JPanel options = new JPanel(new FlowLayout(FlowLayout.LEFT));
        options.add(new JLabel("New requests are due in (days):"));
        options.add(deadlineDays);
        options.add(new JLabel("     Allocation strategy:"));
        options.add(strategyBox);

        JPanel buttons = new JPanel(new GridLayout(0, 3, 6, 6));
        buttons.add(button("Raise requests for low stock", this::raiseRequests));
        buttons.add(button("Process next request", this::processNext));
        buttons.add(button("Process all requests", this::processAll));
        buttons.add(button("Allocate a product with the chosen strategy...", this::allocateProduct));
        buttons.add(button("Record a delivery...", this::recordDelivery));
        buttons.add(button("Cancel selected request", this::cancelSelected));
        buttons.add(button("Change priority of selected...", this::changePriority));
        buttons.add(button("Raise requests near their deadline", this::escalateDeadline));
        buttons.add(button("Raise requests for demand spikes", this::escalateSpikes));

        JPanel top = new JPanel(new BorderLayout());
        top.add(options, BorderLayout.NORTH);
        top.add(buttons, BorderLayout.CENTER);

        JScrollPane pendingScroll = new JScrollPane(pendingTable);
        pendingScroll.setBorder(BorderFactory.createTitledBorder("Pending requests (most urgent first)"));
        JScrollPane unfulfilledScroll = new JScrollPane(unfulfilledTable);
        unfulfilledScroll.setBorder(BorderFactory.createTitledBorder("Unfulfilled requests (waiting for stock)"));
        JPanel tables = new JPanel(new GridLayout(2, 1, 0, 6));
        tables.add(pendingScroll);
        tables.add(unfulfilledScroll);

        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.add(top, BorderLayout.NORTH);
        panel.add(tables, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildDemandTab() {
        JTextField store = new JTextField(6);
        JTextField product = new JTextField(6);
        JTextField units = new JTextField(6);
        JTextField daysAgo = new JTextField("0", 4);

        JButton record = new JButton("Record sale");
        record.addActionListener(e -> recordSale(store.getText(), product.getText(),
                units.getText(), daysAgo.getText()));
        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT));
        form.add(new JLabel("Store id"));
        form.add(store);
        form.add(new JLabel("Product code"));
        form.add(product);
        form.add(new JLabel("Units sold"));
        form.add(units);
        form.add(new JLabel("Days ago"));
        form.add(daysAgo);
        form.add(record);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(button("Demand report", this::demandReport));
        buttons.add(button("Show emerging shortages", this::showEmergingShortages));
        buttons.add(button("Raise early requests for them", this::raiseEarlyRequests));

        JPanel top = new JPanel(new BorderLayout());
        top.add(form, BorderLayout.NORTH);
        top.add(buttons, BorderLayout.CENTER);

        demandArea.setEditable(false);
        demandArea.setFont(MONO);
        demandArea.setText("Record sales above (or load the demo data), then use the buttons to analyse them.\n"
                + "Sales are used for demand analysis only and do not change stock levels.");

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(demandArea), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildCompareTab() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Product code"));
        top.add(compareProduct);
        top.add(new JLabel("Assumed centre stock (blank = actual total)"));
        top.add(compareStock);
        top.add(button("Compare all four strategies", this::compareStrategies));

        compareArea.setEditable(false);
        compareArea.setFont(MONO);
        compareArea.setText("Shows how each strategy would split the stock between the pending requests for a product.\n"
                + "Nothing is changed in the system.");

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(compareArea), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildSimulationTab() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Supply as % of average demand"));
        top.add(supplySpinner);
        top.add(earlyBox);
        top.add(button("Run 30-day simulation for all four strategies", this::runSimulation));

        JLabel note = new JLabel("  A separate synthetic network (50 stores, 50 products, 3 centres). "
                + "It does not use the data above.");

        JPanel north = new JPanel(new BorderLayout());
        north.add(top, BorderLayout.NORTH);
        north.add(note, BorderLayout.CENTER);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(north, BorderLayout.NORTH);
        panel.add(new JScrollPane(new JTable(simModel)), BorderLayout.CENTER);
        return panel;
    }


    private static DefaultTableModel tableModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    private void log(String text) {
        logArea.append(text + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void warn(String text) {
        log("! " + text);
        JOptionPane.showMessageDialog(this, text, "Notice", JOptionPane.WARNING_MESSAGE);
    }

    private String emptyToNull(String text) {
        String t = text.trim();
        return t.isEmpty() ? null : t;
    }

    private String[] askFields(String title, String... labels) {
        JPanel panel = new JPanel(new GridLayout(labels.length, 2, 6, 6));
        JTextField[] fields = new JTextField[labels.length];
        for (int i = 0; i < labels.length; i++) {
            panel.add(new JLabel(labels[i]));
            fields[i] = new JTextField(14);
            panel.add(fields[i]);
        }
        int choice = JOptionPane.showConfirmDialog(this, panel, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return null;
        }
        String[] values = new String[labels.length];
        for (int i = 0; i < labels.length; i++) {
            values[i] = fields[i].getText().trim();
        }
        return values;
    }

    private Integer asPositive(String text, String what) {
        try {
            int value = Integer.parseInt(text.trim());
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException e) {

        }
        warn(what + " must be a whole number greater than zero.");
        return null;
    }

    private StockLocation findLocation(String id) {
        Store s = im.getStore(id);
        return s != null ? s : im.getCentre(id);
    }

    private boolean hasOpenRequest(String storeId, String code) {
        for (ReplenishmentRequest r : im.getRequestManager().getAll()) {
            if (r.getStore().getId().equals(storeId) && r.getProductCode().equals(code)) {
                return true;
            }
        }
        for (ReplenishmentRequest r : im.getUnfulfilled()) {
            if (r.getStore().getId().equals(storeId) && r.getProductCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    private AllocationStrategy strategyFor(String name, HashMap<String, Integer> history) {
        switch (name) {
            case "Greedy by priority":
                return new GreedyPriorityStrategy();
            case "Proportional share":
                return new ProportionalStrategy();
            case "Weighted score":
                return new WeightedScoreStrategy(history);
            default:
                return new ReservedStockStrategy(0.6, history);
        }
    }

    private AllocationStrategy makeStrategy(String name) {
        return strategyFor(name, demand.demandByStore());
    }


    private void refreshAll() {
        refreshProducts();
        refreshNetwork();
        refreshRequests();
    }

    private void refreshProducts() {
        showProducts(im.getAllProducts());
    }

    private void showProducts(java.util.Collection<Product> products) {
        ArrayList<Product> sorted = SortUtil.mergeSort(new ArrayList<>(products),
                Comparator.comparing(Product::getCode));
        productModel.setRowCount(0);
        for (Product p : sorted) {
            int stock = im.getTotalCentreStock(p.getCode());
            productModel.addRow(new Object[]{p.getCode(), p.getName(), p.getCategory(),
                    p.getSupplier(), stock, stock > 0 ? "yes" : "no"});
        }
    }

    private void refreshNetwork() {
        ArrayList<Product> products = SortUtil.mergeSort(new ArrayList<>(im.getAllProducts()),
                Comparator.comparing(Product::getCode));
        String[] columns = new String[products.size() + 3];
        columns[0] = "Id";
        columns[1] = "Type";
        columns[2] = "Name";
        for (int i = 0; i < products.size(); i++) {
            columns[i + 3] = products.get(i).getCode();
        }
        DefaultTableModel model = tableModel(columns);

        ArrayList<DistributionCentre> centres = SortUtil.mergeSort(new ArrayList<>(im.getAllCentres()),
                Comparator.comparing(DistributionCentre::getId));
        for (DistributionCentre dc : centres) {
            Object[] row = new Object[columns.length];
            row[0] = dc.getId();
            row[1] = "Centre";
            row[2] = dc.getName();
            for (int i = 0; i < products.size(); i++) {
                row[i + 3] = String.valueOf(dc.getStock(products.get(i).getCode()));
            }
            model.addRow(row);
        }
        ArrayList<Store> stores = SortUtil.mergeSort(new ArrayList<>(im.getAllStores()),
                Comparator.comparing(Store::getId));
        for (Store s : stores) {
            Object[] row = new Object[columns.length];
            row[0] = s.getId();
            row[1] = "Store";
            row[2] = s.getName();
            for (int i = 0; i < products.size(); i++) {
                String code = products.get(i).getCode();
                row[i + 3] = s.getStock(code) + " / " + s.getMinLevel(code);
            }
            model.addRow(row);
        }
        networkTable.setModel(model);
    }

    private void refreshRequests() {
        fillRequests(pendingModel,
                SortUtil.mergeSort(im.getRequestManager().getAll(), RequestManager.ORDER));
        fillRequests(unfulfilledModel, new ArrayList<>(im.getUnfulfilled()));
    }

    private void fillRequests(DefaultTableModel model, List<ReplenishmentRequest> requests) {
        model.setRowCount(0);
        for (ReplenishmentRequest r : requests) {
            model.addRow(new Object[]{r.getId(), r.getStore().getName(), r.getProductCode(),
                    r.getPriority(), r.getQuantityRequired(), r.getQuantityRemaining(), r.getDeadline()});
        }
    }


    private void addProduct() {
        String[] v = askFields("Add product", "Product code", "Name", "Category", "Supplier");
        if (v == null) {
            return;
        }
        String code = v[0].toUpperCase();
        if (code.isEmpty() || v[1].isEmpty()) {
            warn("A code and a name are needed.");
            return;
        }
        if (im.findProduct(code) != null) {
            warn("A product with code " + code + " already exists.");
            return;
        }
        im.addProduct(new Product(code, v[1], v[2], v[3]));
        log("Added product " + code + ".");
        refreshAll();
    }

    private void removeSelectedProduct() {
        int row = productTable.getSelectedRow();
        if (row < 0) {
            warn("Select a product in the table first.");
            return;
        }
        String code = (String) productModel.getValueAt(row, 0);
        int ok = JOptionPane.showConfirmDialog(this,
                "Remove " + code + "? Requests waiting for it are cancelled.",
                "Remove product", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        int cancelled = im.discontinueProduct(code);
        log("Removed product " + code + " and cancelled " + cancelled + " request(s).");
        refreshAll();
    }


    private void addStore() {
        String[] v = askFields("Add store", "Store id", "Store name");
        if (v == null) {
            return;
        }
        String id = v[0].toUpperCase();
        if (id.isEmpty() || v[1].isEmpty()) {
            warn("Both an id and a name are needed.");
            return;
        }
        if (findLocation(id) != null) {
            warn("That id is already used by a store or centre.");
            return;
        }
        im.addStore(new Store(id, v[1]));
        log("Added store " + id + ".");
        refreshAll();
    }

    private void addCentre() {
        String[] v = askFields("Add distribution centre", "Centre id", "Centre name");
        if (v == null) {
            return;
        }
        String id = v[0].toUpperCase();
        if (id.isEmpty() || v[1].isEmpty()) {
            warn("Both an id and a name are needed.");
            return;
        }
        if (findLocation(id) != null) {
            warn("That id is already used by a store or centre.");
            return;
        }
        im.addCentre(new DistributionCentre(id, v[1]));
        log("Added centre " + id + ".");
        refreshAll();
    }

    private void addStock() {
        String[] v = askFields("Add stock", "Store or centre id", "Product code", "Quantity to add");
        if (v == null) {
            return;
        }
        StockLocation location = findLocation(v[0].toUpperCase());
        if (location == null) {
            warn("No store or centre with that id.");
            return;
        }
        String code = v[1].toUpperCase();
        if (im.findProduct(code) == null) {
            warn("No product with that code.");
            return;
        }
        Integer quantity = asPositive(v[2], "Quantity");
        if (quantity == null) {
            return;
        }
        location.addStock(code, quantity);
        log(location.getName() + " now holds " + location.getStock(code) + " of " + code + ".");
        refreshAll();
    }

    private void setMinLevel() {
        String[] v = askFields("Set minimum level", "Store id", "Product code", "Minimum level");
        if (v == null) {
            return;
        }
        Store store = im.getStore(v[0].toUpperCase());
        if (store == null) {
            warn("No store with that id.");
            return;
        }
        String code = v[1].toUpperCase();
        if (im.findProduct(code) == null) {
            warn("No product with that code.");
            return;
        }
        Integer level = asPositive(v[2], "Minimum level");
        if (level == null) {
            return;
        }
        store.setMinLevel(code, level);
        log("Minimum level for " + code + " at " + store.getName() + " set to " + level + ".");
        refreshAll();
    }

    private void removeSelectedStore() {
        int row = networkTable.getSelectedRow();
        if (row < 0) {
            warn("Select a store in the table first.");
            return;
        }
        if (!"Store".equals(networkTable.getValueAt(row, 1))) {
            warn("Only stores can be removed here. The selected row is a centre.");
            return;
        }
        String id = (String) networkTable.getValueAt(row, 0);
        int ok = JOptionPane.showConfirmDialog(this,
                "Remove store " + id + "? Its waiting and unfulfilled requests are cancelled.",
                "Remove store", JOptionPane.OK_CANCEL_OPTION);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        for (ReplenishmentRequest r : im.getRequestManager().getAll()) {
            if (r.getStore().getId().equals(id)) {
                im.cancelRequest(r.getId());
            }
        }
        for (ReplenishmentRequest r : new ArrayList<>(im.getUnfulfilled())) {
            if (r.getStore().getId().equals(id)) {
                im.cancelRequest(r.getId());
            }
        }
        im.removeStore(id);
        log("Removed store " + id + " and its requests.");
        refreshAll();
    }


    private void raiseRequests() {
        LocalDate deadline = LocalDate.now().plusDays((Integer) deadlineDays.getValue());
        int raised = 0;
        for (Store s : im.getAllStores()) {
            for (String code : new ArrayList<>(s.getMinLevels().keySet())) {
                if (hasOpenRequest(s.getId(), code)) {
                    continue;
                }
                if (im.checkAndRequest(s.getId(), code, s.getMinLevel(code), deadline) != null) {
                    raised++;
                }
            }
        }
        log(raised + " request(s) raised for stores below their minimum level (expected demand = the minimum level).");
        refreshAll();
    }

    private void processNext() {
        AllocationResult result = im.processNextRequest();
        log(result == null ? "There are no pending requests." : result.toString());
        refreshAll();
    }

    private void processAll() {
        ArrayList<AllocationResult> results = im.processAllRequests();
        if (results.isEmpty()) {
            log("There are no pending requests.");
        }
        for (AllocationResult r : results) {
            log(r.toString());
        }
        refreshAll();
    }

    private void allocateProduct() {
        String input = JOptionPane.showInputDialog(this, "Product code:");
        if (input == null) {
            return;
        }
        String code = input.trim().toUpperCase();
        String name = (String) strategyBox.getSelectedItem();
        ArrayList<AllocationResult> results = im.allocateBatch(code, makeStrategy(name));
        if (results.isEmpty()) {
            log("There are no pending requests for " + code + ".");
            return;
        }
        log("Allocating " + code + " with " + name + ":");
        for (AllocationResult r : results) {
            log("  " + r);
        }
        refreshAll();
    }

    private void recordDelivery() {
        String[] v = askFields("Record delivery", "Centre id", "Product code", "Quantity delivered");
        if (v == null) {
            return;
        }
        String centreId = v[0].toUpperCase();
        if (im.getCentre(centreId) == null) {
            warn("No centre with that id.");
            return;
        }
        String code = v[1].toUpperCase();
        if (im.findProduct(code) == null) {
            warn("No product with that code.");
            return;
        }
        Integer quantity = asPositive(v[2], "Quantity");
        if (quantity == null) {
            return;
        }
        int requeued = im.receiveDelivery(centreId, code, quantity);
        log("Delivery recorded. " + requeued + " waiting request(s) moved back into the queue.");
        refreshAll();
    }

    private void cancelSelected() {
        int row = pendingTable.getSelectedRow();
        DefaultTableModel model = pendingModel;
        if (row < 0) {
            row = unfulfilledTable.getSelectedRow();
            model = unfulfilledModel;
        }
        if (row < 0) {
            warn("Select a request in one of the two tables first.");
            return;
        }
        int id = (Integer) model.getValueAt(row, 0);
        log(im.cancelRequest(id) ? "Cancelled request " + id + "." : "Request " + id + " was not found.");
        refreshAll();
    }

    private void changePriority() {
        int row = pendingTable.getSelectedRow();
        if (row < 0) {
            warn("Select a pending request first.");
            return;
        }
        int id = (Integer) pendingModel.getValueAt(row, 0);
        String input = JOptionPane.showInputDialog(this, "New priority (1 = most urgent, 3 = least urgent):");
        if (input == null) {
            return;
        }
        Integer priority = asPositive(input, "Priority");
        if (priority == null) {
            return;
        }
        if (priority > 3) {
            warn("Priority must be 1, 2 or 3.");
            return;
        }
        im.getRequestManager().changePriority(id, priority);
        log("Request " + id + " set to priority " + priority + ".");
        refreshAll();
    }

    private void escalateDeadline() {
        int changed = im.escalateByDeadline(LocalDate.now(), 2);
        log(changed + " request(s) raised one priority level (deadline within 2 days).");
        refreshAll();
    }

    private void escalateSpikes() {
        int changed = im.escalateForDemandSpikes(demand, SPIKE_FACTOR);
        log(changed + " request(s) raised one priority level (demand spike).");
        refreshAll();
    }


    private void recordSale(String storeText, String productText, String unitsText, String daysText) {
        String storeId = storeText.trim().toUpperCase();
        String code = productText.trim().toUpperCase();
        if (im.getStore(storeId) == null) {
            warn("No store with that id.");
            return;
        }
        if (im.findProduct(code) == null) {
            warn("No product with that code.");
            return;
        }
        Integer units = asPositive(unitsText, "Units sold");
        if (units == null) {
            return;
        }
        int daysAgo;
        try {
            daysAgo = Integer.parseInt(daysText.trim());
            if (daysAgo < 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            warn("Days ago must be a whole number, 0 or more.");
            return;
        }
        demand.recordSale(new SaleRecord(storeId, code, units, LocalDate.now().minusDays(daysAgo)));
        log("Sale recorded (used for demand analysis only; stock levels are unchanged).");
    }

    private void demandReport() {
        if (demand.size() == 0) {
            demandArea.setText("No sales recorded yet. Record sales above or load the demo data.");
            return;
        }
        ArrayList<String> codes = new ArrayList<>();
        for (Product p : im.getAllProducts()) {
            codes.add(p.getCode());
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Sales records: ").append(demand.size()).append("\n");
        sb.append("Top 3 products by units sold: ").append(demand.topProducts(3)).append("\n");
        sb.append("Top 3 stores by units sold: ").append(demand.topStores(3)).append("\n");
        sb.append("Low-demand products (under ").append(LOW_DEMAND_UNITS).append(" units sold): ")
                .append(demand.lowDemandProducts(codes, LOW_DEMAND_UNITS)).append("\n");
        sb.append("Stores selling at least ").append(HIGH_DAILY_UNITS).append(" units on every active day: ")
                .append(demand.consistentlyHighStores(HIGH_DAILY_UNITS)).append("\n");
        boolean anySpike = false;
        for (String code : codes) {
            if (demand.hasDemandSpike(code, SPIKE_FACTOR)) {
                sb.append("Demand spike: ").append(code).append(" (the latest day is above ")
                        .append(SPIKE_FACTOR).append(" times the earlier daily average)\n");
                anySpike = true;
            }
        }
        if (!anySpike) {
            sb.append("No demand spikes found.\n");
        }
        sb.append("Stores with at least one product below its minimum level: ");
        ArrayList<Store> shortages = im.findStoresWithShortages();
        if (shortages.isEmpty()) {
            sb.append("none");
        }
        for (Store s : shortages) {
            sb.append(s.getName()).append("; ");
        }
        demandArea.setText(sb.toString());
        demandArea.setCaretPosition(0);
    }

    private void showEmergingShortages() {
        ArrayList<ShortageWarning> warnings = im.findEmergingShortages(demand, LocalDate.now(), 4, 3);
        StringBuilder sb = new StringBuilder();
        sb.append(warnings.size()).append(" store(s) will run out within 3 days at their selling rate of the last 4 days");
        sb.append(" and have no open request:\n\n");
        for (ShortageWarning w : warnings) {
            sb.append("  ").append(w).append("\n");
        }
        demandArea.setText(sb.toString());
        demandArea.setCaretPosition(0);
    }

    private void raiseEarlyRequests() {
        ArrayList<ShortageWarning> warnings = im.findEmergingShortages(demand, LocalDate.now(), 4, 3);
        ArrayList<ReplenishmentRequest> raised = im.raiseEarlyRequests(warnings, 7, LocalDate.now());
        log(raised.size() + " early request(s) raised, topping stores up to 7 days of cover.");
        for (ReplenishmentRequest r : raised) {
            log("  " + r);
        }
        refreshAll();
    }


    private void compareStrategies() {
        String code = compareProduct.getText().trim().toUpperCase();
        ArrayList<ReplenishmentRequest> requests = new ArrayList<>();
        for (ReplenishmentRequest r : SortUtil.mergeSort(im.getRequestManager().getAll(), RequestManager.ORDER)) {
            if (r.getProductCode().equals(code)) {
                requests.add(r);
            }
        }
        if (requests.isEmpty()) {
            compareArea.setText("There are no pending requests for \"" + code + "\".");
            return;
        }
        int available;
        String assumed = compareStock.getText().trim();
        if (assumed.isEmpty()) {
            available = im.getTotalCentreStock(code);
        } else {
            Integer parsed = asPositive(assumed, "Assumed stock");
            if (parsed == null) {
                return;
            }
            available = parsed;
        }
        int wanted = 0;
        for (ReplenishmentRequest r : requests) {
            wanted += r.getQuantityRemaining();
        }

        StringBuilder sb = new StringBuilder();
        sb.append(requests.size()).append(" pending request(s) for ").append(code).append(", wanting ")
                .append(wanted).append(" units; ").append(available).append(" units available.\n\n");
        for (String name : STRATEGY_NAMES) {
            int[] amounts = makeStrategy(name).allocate(requests, available);
            sb.append(name).append("\n");
            sb.append(String.format("  total %d | urgent fill %.0f%% | fully met %d | lowest fill %.0f%% | Jain %.3f%n",
                    StrategyEvaluator.total(amounts),
                    100 * StrategyEvaluator.urgentFill(requests, amounts),
                    StrategyEvaluator.fullyMet(requests, amounts),
                    100 * StrategyEvaluator.lowestFill(requests, amounts),
                    StrategyEvaluator.jainIndex(requests, amounts)));
            sb.append("  ");
            for (int i = 0; i < amounts.length; i++) {
                sb.append(requests.get(i).getStore().getName()).append(" ").append(amounts[i]);
                if (i < amounts.length - 1) {
                    sb.append(", ");
                }
            }
            sb.append("\n\n");
        }
        compareArea.setText(sb.toString());
        compareArea.setCaretPosition(0);
    }


    private void runSimulation() {
        double supply = ((Integer) supplySpinner.getValue()) / 100.0;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        try {
            simModel.setRowCount(0);
            for (String name : STRATEGY_NAMES) {
                Simulator.Config cfg = new Simulator.Config();
                cfg.supplyFactor = supply;
                cfg.earlyWarning = earlyBox.isSelected();
                cfg.strategy = strategyFor(name, new HashMap<>());
                Simulator.Result r = Simulator.run(cfg);
                simModel.addRow(new Object[]{name, String.format("%.1f%%", 100 * r.fillRate()),
                        r.stockoutDays, r.requestsRaised, String.format("%.1f%%", 100 * r.fulfilledShare())});
            }
            log("Simulation finished at " + Math.round(supply * 100) + "% supply.");
        } finally {
            setCursor(Cursor.getDefaultCursor());
        }
    }


    private void loadDemoData() {
        if (!im.getAllProducts().isEmpty() || !im.getAllStores().isEmpty() || !im.getAllCentres().isEmpty()) {
            warn("Demo data can only be loaded into an empty system.");
            return;
        }
        String[][] products = {
                {"P001", "Milk 2L", "Dairy", "FarmHome"},
                {"P002", "Bread", "Bakery", "BakeHeaven"},
                {"P003", "Cheddar 400g", "Dairy", "FarmHome"},
                {"P004", "Apples 1kg", "Produce", "OrchardCo"},
                {"P005", "Pasta 500g", "Grocery", "ItalFoods"},
                {"P006", "Orange juice 1L", "Drinks", "SunGrove"}};
        for (String[] p : products) {
            im.addProduct(new Product(p[0], p[1], p[2], p[3]));
        }

        DistributionCentre london = new DistributionCentre("DC1", "London DC");
        DistributionCentre reading = new DistributionCentre("DC2", "Reading DC");
        int[] londonStock = {300, 200, 150, 100, 400, 120};
        int[] readingStock = {150, 100, 80, 60, 200, 0};
        for (int p = 0; p < products.length; p++) {
            london.addStock(products[p][0], londonStock[p]);
            if (readingStock[p] > 0) {
                reading.addStock(products[p][0], readingStock[p]);
            }
        }
        im.addCentre(london);
        im.addCentre(reading);

        String[] storeNames = {"Hounslow Store", "Kingston Store", "Richmond Store", "Twickenham Store"};
        int[][] storeStock = {
                {5, 40, 12, 30, 25, 8},
                {0, 15, 30, 10, 40, 22},
                {35, 5, 18, 28, 12, 30},
                {20, 25, 6, 14, 33, 3}};
        for (int s = 0; s < storeNames.length; s++) {
            Store store = new Store("S" + (s + 1), storeNames[s]);
            for (int p = 0; p < products.length; p++) {
                if (storeStock[s][p] > 0) {
                    store.addStock(products[p][0], storeStock[s][p]);
                }
                store.setMinLevel(products[p][0], 20);
            }
            im.addStore(store);
        }

        Random rnd = new Random(1);
        for (int day = 4; day >= 0; day--) {
            for (int s = 1; s <= storeNames.length; s++) {
                for (int p = 0; p < products.length; p++) {
                    int units = 1 + rnd.nextInt(2 + 3 * (products.length - 1 - p));
                    if (s == 2 && p == 0) {
                        units *= 2;
                    }
                    if (p == 0 && day == 0) {
                        units *= 3;
                    }
                    demand.recordSale(new SaleRecord("S" + s, products[p][0], units,
                            LocalDate.now().minusDays(day)));
                }
            }
        }
        refreshAll();
        log("Demo data loaded: " + products.length + " products, 2 centres, " + storeNames.length
                + " stores and 5 days of sales history.");
    }


    private static class LowStockRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            boolean low = false;
            if (value instanceof String) {
                String text = (String) value;
                int slash = text.indexOf(" / ");
                if (slash > 0) {
                    try {
                        int stock = Integer.parseInt(text.substring(0, slash));
                        int minimum = Integer.parseInt(text.substring(slash + 3));
                        low = stock < minimum;
                    } catch (NumberFormatException e) {
                        low = false;
                    }
                }
            }
            if (!isSelected) {
                c.setForeground(low ? new Color(180, 30, 30) : table.getForeground());
            }
            return c;
        }
    }

    private JPanel buildChartsTab() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(button("Update stock chart", this::updateStockChart));
        top.add(new JLabel("   Product code"));
        top.add(chartProduct);
        top.add(new JLabel("Assumed centre stock (blank = actual)"));
        top.add(chartStock);
        top.add(new JLabel("Measure"));
        top.add(chartMetric);
        top.add(button("Compare strategies", this::updateStrategyChart));

        JPanel charts = new JPanel(new java.awt.GridLayout(1, 2, 10, 0));
        charts.add(stockChart);
        charts.add(strategyChart);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(top, BorderLayout.NORTH);
        panel.add(charts, BorderLayout.CENTER);
        return panel;
    }

    private void updateStockChart() {
        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Double> values = new ArrayList<>();
        for (Store s : im.getAllStores()) {
            int units = 0;
            for (int q : s.getAllStock().values()) {
                units += q;
            }
            labels.add(s.getName());
            values.add((double) units);
        }
        stockChart.setData("Units in stock per store", "units", labels, values, 0);
    }

    private void updateStrategyChart() {
        String code = chartProduct.getText().trim().toUpperCase();
        ArrayList<ReplenishmentRequest> requests = new ArrayList<>();
        for (ReplenishmentRequest r : SortUtil.mergeSort(im.getRequestManager().getAll(), RequestManager.ORDER)) {
            if (r.getProductCode().equals(code)) {
                requests.add(r);
            }
        }
        if (requests.isEmpty()) {
            JOptionPane.showMessageDialog(this, "There are no pending requests for " + code + ".");
            return;
        }
        int available;
        String assumed = chartStock.getText().trim();
        if (assumed.isEmpty()) {
            available = im.getTotalCentreStock(code);
        } else {
            try {
                available = Integer.parseInt(assumed);
                if (available < 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Assumed stock must be a whole number, 0 or more.");
                return;
            }
        }
        String metric = (String) chartMetric.getSelectedItem();

        ArrayList<String> labels = new ArrayList<>();
        ArrayList<Double> values = new ArrayList<>();
        for (String name : STRATEGY_NAMES) {
            int[] amounts = makeStrategy(name).allocate(requests, available);
            double value;
            if (metric.startsWith("Urgent")) {
                value = 100 * StrategyEvaluator.urgentFill(requests, amounts);
            } else if (metric.startsWith("Lowest")) {
                value = 100 * StrategyEvaluator.lowestFill(requests, amounts);
            } else if (metric.startsWith("Fully")) {
                value = StrategyEvaluator.fullyMet(requests, amounts);
            } else {
                value = 100 * StrategyEvaluator.jainIndex(requests, amounts);
            }
            labels.add(name);
            values.add(value);
        }
        boolean percent = !metric.startsWith("Fully");
        strategyChart.setData(metric + " for " + code + " (" + available + " units available)",
                percent ? "%" : "requests", labels, values,
                percent ? 100 : Math.max(5, requests.size()));
    }
}