package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.dtos.CreateOrderRequest;
import com.sergio.microservices.backend.dtos.OrderDTO;
import com.sergio.microservices.backend.entities.Order;
import com.sergio.microservices.backend.entities.Product;
import com.sergio.microservices.backend.eventbridge.OrderEventPublisher;
import com.sergio.microservices.backend.repositories.OrderRepository;
import com.sergio.microservices.backend.repositories.ProductRepository;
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
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderEventPublisher orderEventPublisher;

    @InjectMocks
    private OrderService orderService;

    private Product product;
    private Order order;

    @BeforeEach
    void setUp() {
        product = new Product(1L, "Laptop", "A powerful laptop", new BigDecimal("999.99"), 10);
        order = new Order(1L, 1L, 2, new BigDecimal("1999.98"), Order.Status.PENDING, LocalDateTime.now());
    }

    @Test
    void create_shouldDeductStockAndSaveOrder() {
        CreateOrderRequest request = new CreateOrderRequest(1L, 2);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any())).thenReturn(product);
        when(orderRepository.save(any())).thenReturn(order);

        OrderDTO result = orderService.create(request);

        assertThat(result.productId()).isEqualTo(1L);
        assertThat(result.quantity()).isEqualTo(2);
        assertThat(result.status()).isEqualTo(Order.Status.PENDING);
        assertThat(product.getStock()).isEqualTo(8);
        verify(productRepository).save(product);
        verify(orderRepository).save(any());
    }

    @Test
    void create_whenProductNotFound_shouldThrow() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.create(new CreateOrderRequest(99L, 1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    void create_whenInsufficientStock_shouldThrow() {
        product.setStock(1);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> orderService.create(new CreateOrderRequest(1L, 5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void findById_whenExists_shouldReturnDTO() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        Optional<OrderDTO> result = orderService.findById(1L);

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(1L);
    }

    @Test
    void findById_whenNotExists_shouldReturnEmpty() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(orderService.findById(99L)).isEmpty();
    }

    @Test
    void findAll_shouldReturnAll() {
        when(orderRepository.findAll()).thenReturn(List.of(order));

        assertThat(orderService.findAll()).hasSize(1);
    }

    @Test
    void updateStatus_whenExists_shouldUpdateStatus() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Optional<OrderDTO> result = orderService.updateStatus(1L, Order.Status.CONFIRMED);

        assertThat(result).isPresent();
        assertThat(result.get().status()).isEqualTo(Order.Status.CONFIRMED);
    }

    @Test
    void delete_whenExists_shouldReturnTrue() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        assertThat(orderService.delete(1L)).isTrue();
        verify(orderRepository).deleteById(1L);
    }

    @Test
    void delete_whenNotExists_shouldReturnFalse() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThat(orderService.delete(99L)).isFalse();
        verify(orderRepository, never()).deleteById(any());
    }
}
