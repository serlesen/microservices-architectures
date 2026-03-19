package com.sergio.microservices.backend.entities;

import java.util.UUID;

public class OrderSagaState {

    private UUID sagaId;
    private Long orderId;
    private SagaStatus status;
    private String lastError;

    public OrderSagaState(UUID sagaId, Long orderId, SagaStatus status, String lastError) {
        this.sagaId = sagaId;
        this.orderId = orderId;
        this.status = status;
        this.lastError = lastError;
    }

    public UUID getSagaId() { return sagaId; }
    public void setSagaId(UUID sagaId) { this.sagaId = sagaId; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public SagaStatus getStatus() { return status; }
    public void setStatus(SagaStatus status) { this.status = status; }

    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
}
