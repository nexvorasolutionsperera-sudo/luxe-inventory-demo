package lk.luxeretail.order;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class OrderService {
    private final OrderRepository repository;
    private final ApplicationEventPublisher events;

    public OrderService(OrderRepository repository, ApplicationEventPublisher events) {
        this.repository = repository;
        this.events = events;
    }

    @Transactional
    public Order create(CreateOrderRequest request) {
        Order order = repository.save(new Order(request.productId(), request.quantity()));
        events.publishEvent(new OrderCreated(order.getId(), order.getProductId(), order.getQuantity()));
        return order;
    }

    public Optional<Order> find(Long id) {
        return repository.findById(id);
    }
}
