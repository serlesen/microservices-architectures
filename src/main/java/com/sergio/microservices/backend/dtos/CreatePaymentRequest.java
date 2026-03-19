package com.sergio.microservices.backend.dtos;

public record CreatePaymentRequest(
        Long orderId,
        String paymentMethod
) {}
