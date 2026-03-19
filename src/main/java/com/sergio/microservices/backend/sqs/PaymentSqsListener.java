package com.sergio.microservices.backend.sqs;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.sergio.microservices.backend.events.EventBridgeEnvelope;
import com.sergio.microservices.backend.events.OrderPlacedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;

import java.util.List;

/**
 * Polls the payment-events-queue for OrderPlaced events sent by EventBridge.
 *
 * Responsibility: receive raw SQS messages, unwrap the EventBridge envelope,
 * and delegate to PaymentEventConsumer. No business logic lives here.
 *
 * Message flow:
 *   Order Service → EventBridge (orders-bus) → Rule → SQS → this listener → PaymentEventConsumer
 *
 * Acknowledgement strategy:
 *   We only call deleteMessage AFTER the consumer succeeds. If the consumer throws,
 *   the message is NOT deleted and becomes visible again after the SQS visibility timeout.
 *   This is how "at-least-once" delivery provides automatic retries.
 *   After too many failed attempts, SQS can move the message to a Dead Letter Queue (DLQ).
 */
@Component
public class PaymentSqsListener {

    private static final Logger log = LoggerFactory.getLogger(PaymentSqsListener.class);

    private final SqsClient sqsClient;
    private final PaymentEventConsumer paymentEventConsumer;
    private final ObjectMapper objectMapper;

    @Value("${aws.sqs.payment-queue-url:http://localhost:4566/000000000000/payment-events-queue}")
    private String queueUrl;

    public PaymentSqsListener(SqsClient sqsClient,
                               PaymentEventConsumer paymentEventConsumer,
                               ObjectMapper objectMapper) {
        this.sqsClient = sqsClient;
        this.paymentEventConsumer = paymentEventConsumer;
        this.objectMapper = objectMapper;
    }

    /**
     * Polls SQS every 5 seconds using long polling (waitTimeSeconds=20).
     *
     * Long polling reduces empty responses and cost compared to short polling.
     * The fixedDelay starts counting after the previous execution finishes,
     * so there is no overlap between poll cycles.
     */
    @Scheduled(fixedDelay = 5000)
    public void poll() {
        ReceiveMessageRequest request = ReceiveMessageRequest.builder()
                .queueUrl(queueUrl)
                .maxNumberOfMessages(10)   // batch up to 10 messages per poll
                .waitTimeSeconds(20)       // long polling: wait up to 20s for messages
                .build();

        List<Message> messages = sqsClient.receiveMessage(request).messages();

        if (!messages.isEmpty()) {
            log.debug("Received {} message(s) from SQS", messages.size());
        }

        for (Message message : messages) {
            processMessage(message);
        }
    }

    private void processMessage(Message message) {
        try {
            // Unwrap the EventBridge envelope from the SQS message body.
            // EventBridge wraps your payload in: { "id": "...", "detail-type": "...", "detail": {...} }
            EventBridgeEnvelope<OrderPlacedEvent> envelope = objectMapper.readValue(
                    message.body(),
                    new TypeReference<EventBridgeEnvelope<OrderPlacedEvent>>() {}
            );

            String eventBridgeId = envelope.id();
            String detailType = envelope.detailType();

            log.info("Received EventBridge event [id={}, detail-type={}]", eventBridgeId, detailType);

            if (!"OrderPlaced".equals(detailType)) {
                log.warn("Unexpected detail-type '{}'. Skipping.", detailType);
                deleteMessage(message); // not our event, discard safely
                return;
            }

            // Delegate to the consumer — all business logic lives there
            paymentEventConsumer.processPayment(envelope.detail(), eventBridgeId);

            // Only delete the message from SQS after successful processing.
            // If processPayment throws, we do NOT reach this line, so the message
            // remains in SQS and will be redelivered after the visibility timeout.
            deleteMessage(message);

        } catch (Exception e) {
            // Log the error and let SQS redeliver the message.
            // Do NOT rethrow — that would crash the scheduler thread.
            log.error("Failed to process SQS message [id={}]. Will be redelivered by SQS.",
                    message.messageId(), e);
        }
    }

    private void deleteMessage(Message message) {
        sqsClient.deleteMessage(DeleteMessageRequest.builder()
                .queueUrl(queueUrl)
                .receiptHandle(message.receiptHandle())
                .build());
    }
}
