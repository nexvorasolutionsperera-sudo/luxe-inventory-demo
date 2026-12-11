package lk.ousl.luxe;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

<<<<<<< HEAD
/**
 * Demo inventory API. Stock is kept in memory for the demo; in the real design
 * the hot counters live in Azure Cache for Redis (atomic DECR) and Cosmos DB is
 * the durable record.
 */
=======
>>>>>>> 19ff639f0206c7a3744013a165db2997157d7d5a
@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final Map<String, AtomicInteger> stock = new ConcurrentHashMap<>();

    public InventoryController() {
        stock.put("sku-1001", new AtomicInteger(100));
        stock.put("sku-1002", new AtomicInteger(5));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable String id) {
        AtomicInteger qty = stock.get(id);
        if (qty == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of("id", id, "available", qty.get()));
    }

    /** Atomically reserves one unit; two shoppers can never get the last item. */
    @PostMapping("/{id}/reserve")
    public ResponseEntity<Map<String, Object>> reserve(@PathVariable String id) {
        AtomicInteger qty = stock.get(id);
        if (qty == null) {
            return ResponseEntity.notFound().build();
        }
        int before;
        do {
            before = qty.get();
            if (before <= 0) {
                return ResponseEntity.status(409).body(Map.of("id", id, "message", "sold out"));
            }
        } while (!qty.compareAndSet(before, before - 1));
        return ResponseEntity.ok(Map.of("id", id, "reserved", true, "remaining", before - 1));
    }
}
