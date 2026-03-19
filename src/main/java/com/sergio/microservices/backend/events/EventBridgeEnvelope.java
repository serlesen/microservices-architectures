package com.sergio.microservices.backend.events;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The outer envelope that EventBridge wraps around every event before
 * delivering it to SQS targets.
 *
 * When EventBridge routes to SQS, the SQS message body looks like:
 *
 * {
 *   "version": "0",
 *   "id": "abc-123-def",           <-- stable across SQS redeliveries, use for idempotency
 *   "source": "com.sergio.orderservice",
 *   "detail-type": "OrderPlaced",
 *   "account": "000000000000",
 *   "time": "2024-01-15T10:30:00Z",
 *   "region": "us-east-1",
 *   "detail": { ...your actual event payload... }
 * }
 *
 * @param <T> the type of the "detail" payload
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record EventBridgeEnvelope<T>(

        /**
         * The unique EventBridge event ID.
         * Use this as the idempotency key — not the SQS message ID.
         * EventBridge guarantees this is the same across SQS redeliveries.
         */
        String id,

        String source,

        @JsonProperty("detail-type")
        String detailType,

        T detail
) {}
