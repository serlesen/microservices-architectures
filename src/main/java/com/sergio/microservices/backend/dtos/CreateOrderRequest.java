package com.sergio.microservices.backend.dtos;

public record CreateOrderRequest(
        Long productId,
        Integer quantity
) {}
