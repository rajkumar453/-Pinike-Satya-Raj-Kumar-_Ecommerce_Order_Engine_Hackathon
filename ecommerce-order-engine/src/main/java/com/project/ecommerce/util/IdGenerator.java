package com.project.ecommerce.util;

import java.util.concurrent.atomic.AtomicInteger;

public class IdGenerator {
    private static final AtomicInteger orderSeq = new AtomicInteger(1000);
    private static final AtomicInteger paymentSeq = new AtomicInteger(5000);

    public static String generateOrderId() {
        return "ORD-" + orderSeq.incrementAndGet();
    }

    public static String generatePaymentId() {
        return "PAY-" + paymentSeq.incrementAndGet();
    }
}
