import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DataStoreTest {

    @TempDir
    Path folder;

    @Test
    void saveThenLoadKeepsProductsAndStock() throws IOException {
        InventoryManager im = new InventoryManager();
        im.addProduct(new Product("P1", "Beans, tinned", "Food", "Acme"));
        im.addCentre(new DistributionCentre("DC1", "North Centre"));
        Store shop = new Store("S1", "High Street");
        im.addStore(shop);
        im.getCentre("DC1").setStock("P1", 80);
        shop.setStock("P1", 5);
        shop.setMinLevel("P1", 20);

        DataStore.save(im, folder);
        InventoryManager loaded = DataStore.load(folder);

        assertEquals(1, loaded.getAllProducts().size());
        assertEquals(1, loaded.getAllStores().size());
        assertEquals(1, loaded.getAllCentres().size());
        assertEquals(80, loaded.getCentre("DC1").getStock("P1"));

        Store s = loaded.getAllStores().iterator().next();
        assertEquals(5, s.getStock("P1"));
        assertEquals(20, s.getMinLevel("P1"));
    }

    @Test
    void emptySystemRoundTrips() throws IOException {
        DataStore.save(new InventoryManager(), folder);
        InventoryManager loaded = DataStore.load(folder);
        assertTrue(loaded.getAllProducts().isEmpty());
        assertTrue(loaded.getAllStores().isEmpty());
    }
}