package com.sergio.microservices.backend.dtos;

import com.sergio.microservices.backend.entities.Payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentDTO(
        Long id,
        Long orderId,
        BigDecimal amount,
        Payment.Status status,
        String paymentMethod,
        LocalDateTime createdAt
) {}
