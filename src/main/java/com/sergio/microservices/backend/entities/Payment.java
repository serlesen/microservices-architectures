package com.sergio.microservices.backend.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment {

    public enum Status { PENDING, COMPLETED, FAILED }

    private Long id;
    private Long orderId;
    private BigDecimal amount;
    private Status status;
    private String paymentMethod;
    private LocalDateTime createdAt;

    public Payment() {}

    public Payment(Long id, Long orderId, BigDecimal amount, Status status, String paymentMethod, LocalDateTime createdAt) {
        this.id = id;
        this.orderId = orderId;
        this.amount = amount;
        this.status = status;
        this.paymentMethod = paymentMethod;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
