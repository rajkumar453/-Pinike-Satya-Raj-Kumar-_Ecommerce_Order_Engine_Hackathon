package com.project.ecommerce.events;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class EventBus {
    private static final EventBus INSTANCE = new EventBus();
    private final List<String> processedEvents = Collections.synchronizedList(new ArrayList<>());
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public enum EventType {
        ORDER_CREATED, PAYMENT_SUCCESS, PAYMENT_FAILED,
        INVENTORY_UPDATED, ORDER_CANCELLED, ORDER_SHIPPED, ORDER_DELIVERED
    }

    private EventBus() {}
    public static EventBus getInstance() { return INSTANCE; }

    public void publish(EventType type, String payload) {
        String event = String.format("[%s] EVENT: %s | %s",
                LocalDateTime.now().format(FMT), type, payload);
        processedEvents.add(event);
        System.out.println("  [EVENT] 📢 " + type + " → " + payload);
    }

    public void printProcessedEvents() {
        System.out.println("\n========== EVENT LOG ==========");
        if (processedEvents.isEmpty()) System.out.println("  No events yet.");
        else processedEvents.forEach(e -> System.out.println("  " + e));
        System.out.println("================================");
    }
}
