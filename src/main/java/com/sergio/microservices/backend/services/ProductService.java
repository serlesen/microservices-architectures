package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.dtos.CreateProductRequest;
import com.sergio.microservices.backend.dtos.ProductDTO;
import com.sergio.microservices.backend.entities.Product;
import com.sergio.microservices.backend.repositories.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public ProductDTO create(CreateProductRequest request) {
        Product product = new Product(null, request.name(), request.description(), request.price(), request.stock());
        return toDTO(productRepository.save(product));
    }

    public Optional<ProductDTO> findById(Long id) {
        return productRepository.findById(id).map(this::toDTO);
    }

    public List<ProductDTO> findAll() {
        return productRepository.findAll().stream().map(this::toDTO).toList();
    }

    public Optional<ProductDTO> update(Long id, CreateProductRequest request) {
        return productRepository.findById(id).map(product -> {
            product.setName(request.name());
            product.setDescription(request.description());
            product.setPrice(request.price());
            product.setStock(request.stock());
            return toDTO(productRepository.save(product));
        });
    }

    public boolean delete(Long id) {
        if (productRepository.findById(id).isEmpty()) return false;
        productRepository.deleteById(id);
        return true;
    }

    private ProductDTO toDTO(Product product) {
        return new ProductDTO(product.getId(), product.getName(), product.getDescription(), product.getPrice(), product.getStock());
    }
}
