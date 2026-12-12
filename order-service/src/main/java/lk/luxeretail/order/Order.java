package lk.luxeretail.order;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "orders")
public class Order {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String productId;
    private int quantity;
    private String status;
    private Instant createdAt;

    protected Order() { }

    public Order(String productId, int quantity) {
        this.productId = productId;
        this.quantity = quantity;
        this.status = "CONFIRMED";
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
