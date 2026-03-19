package com.sergio.microservices.backend.events;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Event contract for "OrderPlaced".
 *
 * IMPORTANT: Treat this like a public REST API. Breaking changes will silently
 * crash downstream consumers. Rules:
 *   - Never remove or rename existing fields.
 *   - Never change a field type.
 *   - Adding new optional fields is safe.
 *   - For incompatible changes, create OrderPlacedEvent.v2 instead.
 *
 * @JsonIgnoreProperties(ignoreUnknown = true) implements the "Tolerant Reader" pattern:
 * consumers must not fail when the producer adds new fields they don't know yet.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderPlacedEvent(
        Long orderId,
        Long productId,
        Integer quantity,
        BigDecimal totalPrice,
        Instant placedAt
) {}
