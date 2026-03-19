package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.dtos.PlaceOrderRequest;
import com.sergio.microservices.backend.entities.Order;
import com.sergio.microservices.backend.entities.OrderSagaState;
import com.sergio.microservices.backend.entities.SagaStatus;
import com.sergio.microservices.backend.entities.ShippingTask;
import com.sergio.microservices.backend.repositories.OrderRepository;
import com.sergio.microservices.backend.repositories.OrderSagaStateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderSagaOrchestratorTest {

    @Mock private InventoryService inventoryService;
    @Mock private PaymentService paymentService;
    @Mock private ShippingService shippingService;
    @Mock private OrderSagaStateRepository sagaStateRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private RetryQueue retryQueue;

    @InjectMocks
    private OrderSagaOrchestrator orchestrator;

    private PlaceOrderRequest request;

    @BeforeEach
    void setUp() {
        request = new PlaceOrderRequest(1L, 2, new BigDecimal("1999.98"), "CREDIT_CARD");
        Order savedOrder = new Order(1L, 1L, 2, new BigDecimal("1999.98"), Order.Status.PENDING, LocalDateTime.now());
        when(orderRepository.save(any())).thenReturn(savedOrder);
        when(sagaStateRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void execute_happyPath_shouldCompleteAllStepsAndReturnOrderCompleted() {
        OrderSagaState result = orchestrator.execute(request);

        assertThat(result.getStatus()).isEqualTo(SagaStatus.ORDER_COMPLETED);
        assertThat(result.getLastError()).isNull();
        verify(inventoryService).reserve(1L, 2);
        verify(paymentService).charge(1L, new BigDecimal("1999.98"), "CREDIT_CARD");
        verify(shippingService).schedule(1L);
        verify(inventoryService).confirm(1L);
        verify(retryQueue, never()).enqueue(any());
    }

    @Test
    void execute_whenPaymentFails_shouldCompensateInventoryAndReturnCompensated() {
        // Payment is the Pivot — failure here means we are still in compensatable territory
        doThrow(new IllegalStateException("Payment declined"))
                .when(paymentService).charge(any(), any(), any());

        OrderSagaState result = orchestrator.execute(request);

        assertThat(result.getStatus()).isEqualTo(SagaStatus.COMPENSATED);
        assertThat(result.getLastError()).isEqualTo("Payment declined");
        verify(inventoryService).reserve(1L, 2);
        verify(inventoryService).release(1L, 2); // compensating transaction
        verify(shippingService, never()).schedule(any());
        verify(retryQueue, never()).enqueue(any());
    }

    @Test
    void execute_whenInventoryFails_shouldReturnInventoryFailedWithNoCompensation() {
        doThrow(new IllegalStateException("Insufficient stock"))
                .when(inventoryService).reserve(any(), any());

        OrderSagaState result = orchestrator.execute(request);

        assertThat(result.getStatus()).isEqualTo(SagaStatus.INVENTORY_FAILED);
        verify(inventoryService, never()).release(any(), any());
        verify(paymentService, never()).charge(any(), any(), any());
    }

    @Test
    void execute_whenShippingFails_shouldEnqueueRetryAndNotRefund() {
        // Shipping is past the Pivot — we do NOT compensate, we retry
        doThrow(new RuntimeException("Shipping provider unavailable"))
                .when(shippingService).schedule(any());

        orchestrator.execute(request);

        verify(inventoryService, never()).release(any(), any());
        ArgumentCaptor<ShippingTask> taskCaptor = ArgumentCaptor.forClass(ShippingTask.class);
        verify(retryQueue).enqueue(taskCaptor.capture());
        assertThat(taskCaptor.getValue().orderId()).isEqualTo(1L);
        assertThat(taskCaptor.getValue().attempt()).isEqualTo(0);
    }
}
