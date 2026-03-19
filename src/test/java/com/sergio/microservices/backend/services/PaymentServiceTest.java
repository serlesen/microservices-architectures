package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.dtos.CreatePaymentRequest;
import com.sergio.microservices.backend.dtos.PaymentDTO;
import com.sergio.microservices.backend.entities.Order;
import com.sergio.microservices.backend.entities.Payment;
import com.sergio.microservices.backend.repositories.OrderRepository;
import com.sergio.microservices.backend.repositories.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private PaymentService paymentService;

    private Order order;
    private Payment payment;

    @BeforeEach
    void setUp() {
        order = new Order(1L, 1L, 2, new BigDecimal("1999.98"), Order.Status.PENDING, LocalDateTime.now());
        payment = new Payment(1L, 1L, new BigDecimal("1999.98"), Payment.Status.COMPLETED, "CREDIT_CARD", LocalDateTime.now());
    }

    @Test
    void charge_shouldSavePaymentAndConfirmOrder() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(paymentRepository.save(any())).thenReturn(payment);
        when(orderRepository.save(any())).thenReturn(order);

        paymentService.charge(1L, new BigDecimal("1999.98"), "CREDIT_CARD");

        assertThat(order.getStatus()).isEqualTo(Order.Status.CONFIRMED);
        verify(paymentRepository).save(any());
        verify(orderRepository).save(order);
    }

    @Test
    void charge_whenPaymentMethodIsFail_shouldThrow() {
        assertThatThrownBy(() -> paymentService.charge(1L, new BigDecimal("1999.98"), "FAIL"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Payment declined");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void charge_whenOrderNotFound_shouldThrow() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.charge(99L, new BigDecimal("100"), "CREDIT_CARD"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Order not found");
    }

    @Test
    void create_shouldSavePaymentAndConfirmOrder() {
        CreatePaymentRequest request = new CreatePaymentRequest(1L, "CREDIT_CARD");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(paymentRepository.save(any())).thenReturn(payment);
        when(orderRepository.save(any())).thenReturn(order);

        PaymentDTO result = paymentService.create(request);

        assertThat(result.orderId()).isEqualTo(1L);
        assertThat(result.status()).isEqualTo(Payment.Status.COMPLETED);
        assertThat(result.paymentMethod()).isEqualTo("CREDIT_CARD");
        assertThat(order.getStatus()).isEqualTo(Order.Status.CONFIRMED);
        verify(orderRepository).save(order);
    }

    @Test
    void create_whenOrderNotFound_shouldThrow() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.create(new CreatePaymentRequest(99L, "CREDIT_CARD")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Order not found");
    }

    @Test
    void findById_whenExists_shouldReturnDTO() {
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

        Optional<PaymentDTO> result = paymentService.findById(1L);

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(1L);
    }

    @Test
    void findById_whenNotExists_shouldReturnEmpty() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(paymentService.findById(99L)).isEmpty();
    }

    @Test
    void findAll_shouldReturnAll() {
        when(paymentRepository.findAll()).thenReturn(List.of(payment));

        assertThat(paymentService.findAll()).hasSize(1);
    }

    @Test
    void delete_whenExists_shouldReturnTrue() {
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));

        assertThat(paymentService.delete(1L)).isTrue();
        verify(paymentRepository).deleteById(1L);
    }

    @Test
    void delete_whenNotExists_shouldReturnFalse() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(paymentService.delete(99L)).isFalse();
        verify(paymentRepository, never()).deleteById(any());
    }
}
