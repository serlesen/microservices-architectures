package com.sergio.microservices.backend.dtos;

import java.math.BigDecimal;

public record CreateProductRequest(
        String name,
        String description,
        BigDecimal price,
        Integer stock
) {}
