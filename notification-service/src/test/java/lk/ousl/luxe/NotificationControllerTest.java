package lk.ousl.luxe;

import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NotificationControllerTest {

    @Test
    void rejectsOrderConfirmationWithoutRequiredFields() {
        NotificationController controller = new NotificationController();
        var response = controller.sendOrderConfirmation(Map.of("orderId", "ORD-123"));
        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void sendsOrderConfirmationAndListsIt() {
        NotificationController controller = new NotificationController();
        var createResponse = controller.sendOrderConfirmation(Map.of(
                "orderId", "ORD-12345678",
                "customerEmail", "kevin@ousl.lk",
                "sku", "sku-1002"
        ));
        assertEquals(201, createResponse.getStatusCode().value());
        assertEquals(200, controller.getAllNotifications().getStatusCode().value());
    }
}