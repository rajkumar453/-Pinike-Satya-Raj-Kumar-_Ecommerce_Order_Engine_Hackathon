package com.project.ecommerce.util;

public class Constants {
    public static final int LOW_STOCK_THRESHOLD = 5;
    public static final long RESERVATION_EXPIRY_MS = 30_000;

    public static final double BULK_DISCOUNT_MIN_TOTAL = 1000.0;
    public static final double BULK_DISCOUNT_RATE = 0.10;
    public static final int QUANTITY_DISCOUNT_THRESHOLD = 3;
    public static final double QUANTITY_DISCOUNT_RATE = 0.05;

    public static final double PAYMENT_FAILURE_PROBABILITY = 0.30;

    public static final String COUPON_SAVE10 = "SAVE10";
    public static final double COUPON_SAVE10_RATE = 0.10;
    public static final String COUPON_FLAT200 = "FLAT200";
    public static final double COUPON_FLAT200_AMOUNT = 200.0;

    public static final int FRAUD_ORDERS_PER_MINUTE = 3;
    public static final double FRAUD_HIGH_VALUE_THRESHOLD = 10_000.0;
}
