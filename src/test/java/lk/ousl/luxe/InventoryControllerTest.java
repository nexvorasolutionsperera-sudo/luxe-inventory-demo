package lk.ousl.luxe;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class InventoryControllerTest {

    @Test
    void lastUnitIsReservedOnlyOnce() {
        InventoryController c = new InventoryController();
        for (int i = 0; i < 5; i++) {
            assertEquals(200, c.reserve("sku-1002").getStatusCode().value());
        }
        assertEquals(409, c.reserve("sku-1002").getStatusCode().value());
    }

    @Test
    void unknownSkuReturns404() {
        assertEquals(404, new InventoryController().get("nope").getStatusCode().value());
    }
}
