package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.entities.Product;
import com.sergio.microservices.backend.repositories.ProductRepository;
import org.springframework.stereotype.Service;

@Service
public class InventoryService {

    private final ProductRepository productRepository;

    public InventoryService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Compensatable — applies a Semantic Lock so other processes see LOCKED_BY_SAGA
    public void reserve(Long productId, Integer quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));

        if (product.getInventoryStatus() == Product.InventoryStatus.LOCKED_BY_SAGA) {
            throw new IllegalStateException("Product is already locked by another saga: " + productId);
        }
        if (product.getStock() < quantity) {
            throw new IllegalStateException("Insufficient stock for product: " + productId);
        }

        product.setInventoryStatus(Product.InventoryStatus.LOCKED_BY_SAGA);
        product.setStock(product.getStock() - quantity);
        productRepository.save(product);
    }

    // Compensating transaction — undoes the reservation when the Pivot (payment) fails
    public void release(Long productId, Integer quantity) {
        productRepository.findById(productId).ifPresent(product -> {
            product.setInventoryStatus(Product.InventoryStatus.AVAILABLE);
            product.setStock(product.getStock() + quantity);
            productRepository.save(product);
        });
    }

    // Called after the Pivot succeeds — unlocks without restoring stock
    public void confirm(Long productId) {
        productRepository.findById(productId).ifPresent(product -> {
            product.setInventoryStatus(Product.InventoryStatus.AVAILABLE);
            productRepository.save(product);
        });
    }
}
