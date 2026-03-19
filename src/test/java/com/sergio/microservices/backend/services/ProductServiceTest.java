package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.dtos.CreateProductRequest;
import com.sergio.microservices.backend.dtos.ProductDTO;
import com.sergio.microservices.backend.entities.Product;
import com.sergio.microservices.backend.repositories.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product product;

    @BeforeEach
    void setUp() {
        product = new Product(1L, "Laptop", "A powerful laptop", new BigDecimal("999.99"), 10);
    }

    @Test
    void create_shouldSaveAndReturnDTO() {
        CreateProductRequest request = new CreateProductRequest("Laptop", "A powerful laptop", new BigDecimal("999.99"), 10);
        when(productRepository.save(any())).thenReturn(product);

        ProductDTO result = productService.create(request);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.name()).isEqualTo("Laptop");
        assertThat(result.price()).isEqualByComparingTo("999.99");
        verify(productRepository).save(any());
    }

    @Test
    void findById_whenExists_shouldReturnDTO() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        Optional<ProductDTO> result = productService.findById(1L);

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(1L);
    }

    @Test
    void findById_whenNotExists_shouldReturnEmpty() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<ProductDTO> result = productService.findById(99L);

        assertThat(result).isEmpty();
    }

    @Test
    void findAll_shouldReturnAllProducts() {
        when(productRepository.findAll()).thenReturn(List.of(product, new Product(2L, "Phone", "A smartphone", new BigDecimal("499.99"), 20)));

        List<ProductDTO> result = productService.findAll();

        assertThat(result).hasSize(2);
    }

    @Test
    void update_whenExists_shouldUpdateAndReturnDTO() {
        CreateProductRequest request = new CreateProductRequest("Updated Laptop", "Updated desc", new BigDecimal("1099.99"), 5);
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Optional<ProductDTO> result = productService.update(1L, request);

        assertThat(result).isPresent();
        assertThat(result.get().name()).isEqualTo("Updated Laptop");
        assertThat(result.get().stock()).isEqualTo(5);
    }

    @Test
    void update_whenNotExists_shouldReturnEmpty() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<ProductDTO> result = productService.update(99L, new CreateProductRequest("X", "Y", BigDecimal.ONE, 1));

        assertThat(result).isEmpty();
    }

    @Test
    void delete_whenExists_shouldReturnTrue() {
        when(productRepository.findById(1L)).thenReturn(Optional.of(product));

        boolean result = productService.delete(1L);

        assertThat(result).isTrue();
        verify(productRepository).deleteById(1L);
    }

    @Test
    void delete_whenNotExists_shouldReturnFalse() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        boolean result = productService.delete(99L);

        assertThat(result).isFalse();
        verify(productRepository, never()).deleteById(any());
    }
}
