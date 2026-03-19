package com.sergio.microservices.backend.dtos;

import com.sergio.microservices.backend.entities.SagaStatus;

import java.util.UUID;

public record SagaStateDTO(
        UUID sagaId,
        Long orderId,
        SagaStatus status,
        String lastError
) {}
