package lk.ousl.luxe;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    public record NotificationRecord(
            String notificationId,
            String type,
            String orderId,
            String sku,
            String recipient,
            String subject,
            String status,
            String sentAt
    ) {}

    private final List<NotificationRecord> notifications = new CopyOnWriteArrayList<>();

    @PostMapping("/order-confirmed")
    public ResponseEntity<?> sendOrderConfirmation(@RequestBody Map<String, String> request) {
        String orderId = request.get("orderId");
        String customerEmail = request.get("customerEmail");
        String sku = request.getOrDefault("sku", "UNKNOWN-SKU");

        if (orderId == null || orderId.isBlank() || customerEmail == null || customerEmail.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "orderId and customerEmail are required"
            ));
        }

        String notificationId = "NTF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        NotificationRecord record = new NotificationRecord(
                notificationId,
                "ORDER_CONFIRMED",
                orderId,
                sku,
                customerEmail,
                "LuxeRetail Flash Sale: Order " + orderId + " Confirmed!",
                "SENT",
                Instant.now().toString()
        );

        notifications.add(record);
        return ResponseEntity.status(HttpStatus.CREATED).body(record);
    }

    @PostMapping("/sold-out-alert")
    public ResponseEntity<?> sendSoldOutAlert(@RequestBody Map<String, String> request) {
        String customerEmail = request.get("customerEmail");
        String sku = request.get("sku");

        if (customerEmail == null || customerEmail.isBlank() || sku == null || sku.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "message", "customerEmail and sku are required"
            ));
        }

        String notificationId = "NTF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        NotificationRecord record = new NotificationRecord(
                notificationId,
                "SOLD_OUT_ALERT",
                null,
                sku,
                customerEmail,
                "LuxeRetail Flash Sale: Item " + sku + " Sold Out",
                "SENT",
                Instant.now().toString()
        );

        notifications.add(record);
        return ResponseEntity.status(HttpStatus.CREATED).body(record);
    }

    @GetMapping
    public ResponseEntity<?> getAllNotifications() {
        return ResponseEntity.ok(new ArrayList<>(notifications));
    }
}