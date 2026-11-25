public class Main {
    public static void main(String[] args) {
        InventoryManager im = new InventoryManager();

        im.addProduct(new Product("P001", "Milk 2L", "Dairy", "FarmHome"));
        im.addProduct(new Product("P002", "Bread", "Bakery", "BakeHeaven"));

        DistributionCentre dc1 = new DistributionCentre("DC1", "London DC");
        dc1.addStock("P001", 500);
        im.addCentre(dc1);

        Store s1 = new Store("S1", "Hounslow Store");
        s1.addStock("P001", 5);
        s1.setMinLevel("P001", 20);
        im.addStore(s1);

        System.out.println(im.findProduct("P001"));
        System.out.println("Dairy products:" + im.findByCategory("Dairy"));
        System.out.println("Centres with P001:" + im.findCentresWithProduct("P001").size());
        System.out.println("Below 10 at S1:" + im.findBelowThreshold("S1", 15));

        im.addStore(new Store("S2", "Kingston Store"));
        Store s2 = im.getStore("S2");
        s2.setMinLevel("P001", 30);

        im.checkAndRequest("S1", "P001", 40, java.time.LocalDate.now().plusDays(3));
        im.checkAndRequest("S2", "P001", 60, java.time.LocalDate.now().plusDays(1));

        System.out.println("Requests waiting: " + im.getRequestManager().size());
        System.out.println("Next to process: " + im.getRequestManager().peekNext());

        System.out.println();
        System.out.println("--- Allocation ---");
        System.out.println(im.processNextRequest());
        System.out.println(im.processNextRequest());
        System.out.println("London DC P001 stock now: " + dc1.getStock("P001"));
        System.out.println("Unfulfilled requests: " + im.getUnfulfilled().size());
    }
}
