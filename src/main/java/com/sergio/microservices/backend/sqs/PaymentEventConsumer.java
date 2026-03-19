package com.sergio.microservices.backend.sqs;

import com.sergio.microservices.backend.entities.Payment;
import com.sergio.microservices.backend.events.OrderPlacedEvent;
import com.sergio.microservices.backend.repositories.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Idempotent consumer for OrderPlaced events.
 *
 * This class contains pure business logic. It has no knowledge of SQS, EventBridge,
 * or any messaging infrastructure — that is intentional. This design lets you:
 *   - Test the payment logic without any AWS dependencies.
 *   - Swap the transport layer (SQS → Kafka) without touching business logic.
 */
@Service
public class PaymentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);

    private final PaymentRepository paymentRepository;
    private final ProcessedEventRepository processedEventRepository;

    public PaymentEventConsumer(PaymentRepository paymentRepository,
                                ProcessedEventRepository processedEventRepository) {
        this.paymentRepository = paymentRepository;
        this.processedEventRepository = processedEventRepository;
    }

    /**
     * Processes an OrderPlaced event by creating a Payment record.
     *
     * Why idempotency matters here:
     * EventBridge + SQS guarantees "at-least-once" delivery. That sounds fine until
     * you realise it means the same event can arrive twice. Without this check,
     * you would charge a customer's credit card twice for the same order.
     *
     * The idempotency key is the EventBridge event ID (from the envelope's "id" field),
     * NOT the SQS message ID. The EventBridge ID is stable across SQS redeliveries;
     * the SQS message ID is not.
     *
     * In production: the idempotency check and the payment save should happen in the
     * same database transaction so a crash between the two cannot leave them out of sync.
     *
     * @param event          the deserialized order payload
     * @param eventBridgeId  the "id" field from the EventBridge envelope
     */
    public void processPayment(OrderPlacedEvent event, String eventBridgeId) {

        // ── Step 1: Idempotency check ─────────────────────────────────────────
        if (processedEventRepository.exists(eventBridgeId)) {
            log.warn("Duplicate event [id={}] for order {}. Skipping.", eventBridgeId, event.orderId());
            return;
        }

        // ── Step 2: Business logic ────────────────────────────────────────────
        log.info("Processing payment for order {} | amount {}", event.orderId(), event.totalPrice());

        Payment payment = new Payment(
                null,
                event.orderId(),
                event.totalPrice(),
                Payment.Status.COMPLETED,
                "EVENT_DRIVEN",
                LocalDateTime.now()
        );
        paymentRepository.save(payment);

        // ── Step 3: Mark event as processed ──────────────────────────────────
        // In production this must be in the same DB transaction as Step 2.
        // If Step 2 succeeds but this fails, a crash leaves us without the record,
        // and the event will be reprocessed on redelivery — safe, but wasteful.
        processedEventRepository.save(eventBridgeId);

        log.info("Payment created successfully for order {}", event.orderId());
    }
}
