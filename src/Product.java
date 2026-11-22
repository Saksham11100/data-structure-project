public class Product {
    private String code;
    private String name;
    private String category;
    private String supplier;

    public Product(String code, String name, String category, String supplier) {
        this.code = code;
        this.name = name;
        this.category = category;
        this.supplier = supplier;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getSupplier() { return supplier; }

    @Override
    public String toString() {
        return code + " - " + name + " (" + category + ")";
    }
}