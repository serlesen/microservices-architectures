package com.sergio.microservices.backend.dtos;

import java.math.BigDecimal;

public record PlaceOrderRequest(
        Long productId,
        Integer quantity,
        BigDecimal amount,
        String paymentMethod
) {}
