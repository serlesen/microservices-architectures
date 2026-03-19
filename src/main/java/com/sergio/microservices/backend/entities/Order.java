package com.sergio.microservices.backend.entities;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Order {

    public enum Status { PENDING, CONFIRMED, CANCELLED }

    private Long id;
    private Long productId;
    private Integer quantity;
    private BigDecimal totalPrice;
    private Status status;
    private LocalDateTime createdAt;

    public Order() {}

    public Order(Long id, Long productId, Integer quantity, BigDecimal totalPrice, Status status, LocalDateTime createdAt) {
        this.id = id;
        this.productId = productId;
        this.quantity = quantity;
        this.totalPrice = totalPrice;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
