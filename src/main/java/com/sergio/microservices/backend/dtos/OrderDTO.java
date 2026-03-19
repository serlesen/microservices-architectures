package com.sergio.microservices.backend.dtos;

import com.sergio.microservices.backend.entities.Order;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderDTO(
        Long id,
        Long productId,
        Integer quantity,
        BigDecimal totalPrice,
        Order.Status status,
        LocalDateTime createdAt
) {}
