package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.entities.SagaStatus;
import com.sergio.microservices.backend.entities.ShippingTask;
import com.sergio.microservices.backend.repositories.OrderSagaStateRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.logging.Logger;

@Service
public class ShippingService {

    private static final Logger log = Logger.getLogger(ShippingService.class.getName());
    private static final int MAX_ATTEMPTS = 3;

    private final RetryQueue retryQueue;
    private final OrderSagaStateRepository sagaStateRepository;

    public ShippingService(RetryQueue retryQueue, OrderSagaStateRepository sagaStateRepository) {
        this.retryQueue = retryQueue;
        this.sagaStateRepository = sagaStateRepository;
    }

    // Retriable — this step must eventually succeed. Never roll back; always retry.
    public void schedule(Long orderId) {
        log.info("Shipping scheduled for order: " + orderId);
    }

    @PostConstruct
    public void startRetryProcessor() {
        Thread retryThread = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                try {
                    ShippingTask task = retryQueue.poll();
                    if (task != null) {
                        processRetry(task);
                    }
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }, "shipping-retry-processor");
        retryThread.setDaemon(true);
        retryThread.start();
    }

    private void processRetry(ShippingTask task) {
        if (task.attempt() >= MAX_ATTEMPTS) {
            log.severe("Max retry attempts (" + MAX_ATTEMPTS + ") reached for order: " + task.orderId());
            return;
        }
        try {
            schedule(task.orderId());
            sagaStateRepository.findById(task.sagaId()).ifPresent(state -> {
                state.setStatus(SagaStatus.ORDER_COMPLETED);
                sagaStateRepository.save(state);
            });
            log.info("Shipping retry succeeded for order: " + task.orderId());
        } catch (Exception e) {
            log.warning("Retry attempt " + (task.attempt() + 1) + " failed for order: " + task.orderId() + " — " + e.getMessage());
            retryQueue.enqueue(new ShippingTask(task.sagaId(), task.orderId(), task.attempt() + 1));
        }
    }
}
