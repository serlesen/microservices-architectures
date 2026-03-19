package com.sergio.microservices.backend.entities;

public enum SagaStatus {
    STARTED,
    INVENTORY_RESERVED,
    PAYMENT_COMPLETED,
    ORDER_COMPLETED,
    INVENTORY_FAILED,
    PAYMENT_FAILED,
    COMPENSATED
}
