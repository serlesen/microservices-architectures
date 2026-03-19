package com.sergio.microservices.backend.entities;

import java.util.UUID;

public record ShippingTask(UUID sagaId, Long orderId, int attempt) {}
