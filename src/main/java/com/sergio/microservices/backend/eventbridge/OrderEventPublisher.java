package com.sergio.microservices.backend.eventbridge;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.sergio.microservices.backend.events.OrderPlacedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequest;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;
import software.amazon.awssdk.services.eventbridge.model.PutEventsResponse;

@Service
public class OrderEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);

    private static final String EVENT_SOURCE = "com.sergio.orderservice";
    private static final String ORDER_PLACED_DETAIL_TYPE = "OrderPlaced";

    private final EventBridgeClient eventBridgeClient;
    private final ObjectMapper objectMapper;

    @Value("${aws.eventbridge.bus-name:orders-bus}")
    private String eventBusName;

    public OrderEventPublisher(EventBridgeClient eventBridgeClient, ObjectMapper objectMapper) {
        this.eventBridgeClient = eventBridgeClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Publishes an OrderPlaced event to the EventBridge custom bus.
     *
     * Key design principle: fire-and-forget.
     * The producer's job ends the moment EventBridge accepts the event.
     * It has ZERO knowledge of who is consuming it or how many consumers exist.
     * A new team can subscribe to OrderPlaced tomorrow without touching this class.
     */
    public void publishOrderPlaced(OrderPlacedEvent event) {
        String detailJson = serialize(event);

        PutEventsRequestEntry entry = PutEventsRequestEntry.builder()
                .source(EVENT_SOURCE)
                .detailType(ORDER_PLACED_DETAIL_TYPE)
                .detail(detailJson)
                .eventBusName(eventBusName)
                .build();

        PutEventsResponse response = eventBridgeClient.putEvents(
                PutEventsRequest.builder().entries(entry).build()
        );

        if (response.failedEntryCount() > 0) {
            response.entries().stream()
                    .filter(e -> e.errorCode() != null)
                    .forEach(e -> log.error(
                            "Failed to publish OrderPlaced for order {}: [{}] {}",
                            event.orderId(), e.errorCode(), e.errorMessage()
                    ));
            throw new RuntimeException("Failed to publish OrderPlaced event to EventBridge");
        }

        log.info("Published OrderPlaced event for order {} to bus '{}'", event.orderId(), eventBusName);
    }

    private String serialize(OrderPlacedEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JacksonException e) {
            throw new RuntimeException("Failed to serialize OrderPlacedEvent", e);
        }
    }
}
