package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.entities.Product;
import com.sergio.microservices.backend.repositories.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private InventoryService inventoryService;

    private Product product;

    @BeforeEach
    void setUp() {
        product = new Product(1L, "Laptop", "A powerful laptop", new BigDecimal("999.99"), 10);
    }

    @Test
    void reserve_shouldApplySemanticLockAndDeductStock() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        inventoryService.reserve(1L, 3);

        assertThat(product.getStock()).isEqualTo(7);
        assertThat(product.getInventoryStatus()).isEqualTo(Product.InventoryStatus.LOCKED_BY_SAGA);
        verify(productRepository).save(product);
    }

    @Test
    void reserve_whenAlreadyLocked_shouldThrow() {
        product.setInventoryStatus(Product.InventoryStatus.LOCKED_BY_SAGA);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> inventoryService.reserve(1L, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already locked");
    }

    @Test
    void reserve_whenInsufficientStock_shouldThrow() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> inventoryService.reserve(1L, 50))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void reserve_whenProductNotFound_shouldThrow() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.reserve(99L, 1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    void release_shouldUnlockAndRestoreStock() {
        product.setInventoryStatus(Product.InventoryStatus.LOCKED_BY_SAGA);
        product.setStock(7);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        inventoryService.release(1L, 3);

        assertThat(product.getStock()).isEqualTo(10);
        assertThat(product.getInventoryStatus()).isEqualTo(Product.InventoryStatus.AVAILABLE);
        verify(productRepository).save(product);
    }

    @Test
    void confirm_shouldUnlockWithoutRestoringStock() {
        product.setInventoryStatus(Product.InventoryStatus.LOCKED_BY_SAGA);
        product.setStock(7);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        inventoryService.confirm(1L);

        assertThat(product.getStock()).isEqualTo(7);
        assertThat(product.getInventoryStatus()).isEqualTo(Product.InventoryStatus.AVAILABLE);
    }
}
