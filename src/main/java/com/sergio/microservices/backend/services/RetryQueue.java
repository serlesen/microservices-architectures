package com.sergio.microservices.backend.services;

import com.sergio.microservices.backend.entities.ShippingTask;
import org.springframework.stereotype.Component;

import java.util.concurrent.LinkedBlockingQueue;

@Component
public class RetryQueue {

    private final LinkedBlockingQueue<ShippingTask> queue = new LinkedBlockingQueue<>();

    public void enqueue(ShippingTask task) {
        queue.offer(task);
    }

    public ShippingTask poll() {
        return queue.poll();
    }
}
