package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.dtos.PlaceOrderRequest;
import com.sergio.microservices.backend.entities.Order;
import com.sergio.microservices.backend.entities.OrderSagaState;
import com.sergio.microservices.backend.entities.SagaStatus;
import com.sergio.microservices.backend.entities.ShippingTask;
import com.sergio.microservices.backend.repositories.OrderRepository;
import com.sergio.microservices.backend.repositories.OrderSagaStateRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class OrderSagaOrchestrator {

    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final ShippingService shippingService;
    private final OrderSagaStateRepository sagaStateRepository;
    private final OrderRepository orderRepository;
    private final RetryQueue retryQueue;

    public OrderSagaOrchestrator(InventoryService inventoryService, PaymentService paymentService,
                                 ShippingService shippingService, OrderSagaStateRepository sagaStateRepository,
                                 OrderRepository orderRepository, RetryQueue retryQueue) {
        this.inventoryService = inventoryService;
        this.paymentService = paymentService;
        this.shippingService = shippingService;
        this.sagaStateRepository = sagaStateRepository;
        this.orderRepository = orderRepository;
        this.retryQueue = retryQueue;
    }

    public OrderSagaState execute(PlaceOrderRequest request) {
        UUID sagaId = UUID.randomUUID();

        Order order = new Order(null, request.productId(), request.quantity(),
                request.amount(), Order.Status.PENDING, LocalDateTime.now());
        Order savedOrder = orderRepository.save(order);

        OrderSagaState state = new OrderSagaState(sagaId, savedOrder.getId(), SagaStatus.STARTED, null);
        sagaStateRepository.save(state);

        try {
            // Step 1 — COMPENSATABLE: Reserve inventory with Semantic Lock
            inventoryService.reserve(request.productId(), request.quantity());
            updateStatus(state, SagaStatus.INVENTORY_RESERVED);

            // Step 2 — PIVOT (Point of No Return): Charge payment
            paymentService.charge(savedOrder.getId(), request.amount(), request.paymentMethod());
            updateStatus(state, SagaStatus.PAYMENT_COMPLETED);

            // Step 3 — RETRIABLE: Schedule shipping. Cannot fail permanently.
            shippingService.schedule(savedOrder.getId());
            inventoryService.confirm(request.productId());
            updateStatus(state, SagaStatus.ORDER_COMPLETED);

        } catch (Exception e) {
            state.setLastError(e.getMessage());
            handleFailure(sagaId, state, request);
        }

        return state;
    }

    private void handleFailure(UUID sagaId, OrderSagaState state, PlaceOrderRequest request) {
        if (state.getStatus() == SagaStatus.INVENTORY_RESERVED) {
            // Payment (the Pivot) failed — we are BEFORE the point of no return.
            // Compensate: release the inventory reservation.
            inventoryService.release(request.productId(), request.quantity());
            updateStatus(state, SagaStatus.COMPENSATED);

        } else if (state.getStatus() == SagaStatus.PAYMENT_COMPLETED) {
            // Shipping failed — we are PAST the pivot. We do NOT refund.
            // Enqueue for retry until it succeeds.
            retryQueue.enqueue(new ShippingTask(sagaId, state.getOrderId(), 0));

        } else {
            // Failed before any reservation (e.g., product not found)
            updateStatus(state, SagaStatus.INVENTORY_FAILED);
        }
    }

    private void updateStatus(OrderSagaState state, SagaStatus status) {
        state.setStatus(status);
        sagaStateRepository.save(state);
    }
}
