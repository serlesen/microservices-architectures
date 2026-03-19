package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.dtos.CreateOrderRequest;
import com.sergio.microservices.backend.dtos.OrderDTO;
import com.sergio.microservices.backend.entities.Order;
import com.sergio.microservices.backend.entities.Product;
import com.sergio.microservices.backend.eventbridge.OrderEventPublisher;
import com.sergio.microservices.backend.events.OrderPlacedEvent;
import com.sergio.microservices.backend.repositories.OrderRepository;
import com.sergio.microservices.backend.repositories.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final OrderEventPublisher orderEventPublisher;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        OrderEventPublisher orderEventPublisher) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.orderEventPublisher = orderEventPublisher;
    }

    public OrderDTO create(CreateOrderRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + request.productId()));

        if (product.getStock() < request.quantity()) {
            throw new IllegalArgumentException("Insufficient stock for product: " + request.productId());
        }

        product.setStock(product.getStock() - request.quantity());
        productRepository.save(product);

        BigDecimal totalPrice = product.getPrice().multiply(BigDecimal.valueOf(request.quantity()));
        Order order = new Order(null, request.productId(), request.quantity(), totalPrice, Order.Status.PENDING, LocalDateTime.now());
        Order savedOrder = orderRepository.save(order);

        // Publish the OrderPlaced event to EventBridge.
        // The order service's job ends here — it does NOT call the payment service directly.
        // Payment processing is triggered asynchronously by whoever subscribes to this event.
        OrderPlacedEvent event = new OrderPlacedEvent(
                savedOrder.getId(),
                savedOrder.getProductId(),
                savedOrder.getQuantity(),
                savedOrder.getTotalPrice(),
                Instant.now()
        );
        orderEventPublisher.publishOrderPlaced(event);

        return toDTO(savedOrder);
    }

    public Optional<OrderDTO> findById(Long id) {
        return orderRepository.findById(id).map(this::toDTO);
    }

    public List<OrderDTO> findAll() {
        return orderRepository.findAll().stream().map(this::toDTO).toList();
    }

    public Optional<OrderDTO> updateStatus(Long id, Order.Status status) {
        return orderRepository.findById(id).map(order -> {
            order.setStatus(status);
            return toDTO(orderRepository.save(order));
        });
    }

    public boolean delete(Long id) {
        if (orderRepository.findById(id).isEmpty()) return false;
        orderRepository.deleteById(id);
        return true;
    }

    private OrderDTO toDTO(Order order) {
        return new OrderDTO(order.getId(), order.getProductId(), order.getQuantity(), order.getTotalPrice(), order.getStatus(), order.getCreatedAt());
    }
}
