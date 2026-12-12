package lk.luxeretail.order;

public record OrderCreated(Long orderId, String productId, int quantity) { }
