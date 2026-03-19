package com.sergio.microservices.backend.sqs;

import org.springframework.stereotype.Repository;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks EventBridge event IDs that have already been successfully processed.
 *
 * In a real production system this would be a database table with a unique constraint
 * on the event_id column — so that concurrent duplicates are rejected at the DB level.
 *
 * This in-memory implementation works for demos but loses its state on restart.
 * A database-backed version would survive restarts and scale across multiple instances.
 */
@Repository
public class ProcessedEventRepository {

    // ConcurrentHashMap used as a Set for thread-safe duplicate detection
    private final Set<String> processedEventIds = ConcurrentHashMap.newKeySet();

    public boolean exists(String eventId) {
        return processedEventIds.contains(eventId);
    }

    public void save(String eventId) {
        processedEventIds.add(eventId);
    }
}
