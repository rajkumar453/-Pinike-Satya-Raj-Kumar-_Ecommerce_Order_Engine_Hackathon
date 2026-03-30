package com.project.ecommerce.fraud;

import com.project.ecommerce.audit.AuditLogger;
import com.project.ecommerce.util.Constants;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class FraudDetectionService {
    private static final FraudDetectionService INSTANCE = new FraudDetectionService();
    private final Map<String, List<Long>> orderTimestamps = new ConcurrentHashMap<>();
    private final Set<String> flaggedUsers = ConcurrentHashMap.newKeySet();
    private final AuditLogger auditLogger = AuditLogger.getInstance();

    private FraudDetectionService() {}
    public static FraudDetectionService getInstance() { return INSTANCE; }

    public void checkAndFlag(String userId, double orderAmount) {
        long now = Instant.now().toEpochMilli();
        orderTimestamps.computeIfAbsent(userId, k -> Collections.synchronizedList(new ArrayList<>()));
        List<Long> times = orderTimestamps.get(userId);
        times.add(now);

        // Keep only last 60 seconds
        times.removeIf(t -> now - t > 60_000);

        boolean fraudDetected = false;

        if (times.size() >= Constants.FRAUD_ORDERS_PER_MINUTE) {
            System.out.println("  [FRAUD] ⚠ User " + userId + " placed " + times.size() + " orders in 1 minute!");
            flaggedUsers.add(userId);
            auditLogger.log("[FRAUD] Flagged user " + userId + " | rapid orders=" + times.size());
            fraudDetected = true;
        }

        if (orderAmount >= Constants.FRAUD_HIGH_VALUE_THRESHOLD) {
            System.out.printf("  [FRAUD] ⚠ High-value order detected: ₹%.2f by %s%n", orderAmount, userId);
            flaggedUsers.add(userId);
            auditLogger.log("[FRAUD] High-value order by " + userId + " | amount=₹" + orderAmount);
            fraudDetected = true;
        }

        if (!fraudDetected) {
            System.out.println("  [FRAUD] ✓ Order passed fraud check for " + userId);
        }
    }

    public void printFlaggedUsers() {
        System.out.println("\n========== FLAGGED USERS ==========");
        if (flaggedUsers.isEmpty()) System.out.println("  No flagged users.");
        else flaggedUsers.forEach(u -> System.out.println("  ⚠ " + u));
        System.out.println("====================================");
    }
}
