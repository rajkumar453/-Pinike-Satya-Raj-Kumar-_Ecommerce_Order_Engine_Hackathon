package com.project.ecommerce.model;

public class Payment {
    private final String paymentId;
    private final String orderId;
    private final double amount;
    private final boolean success;
    private final String failureReason;

    public Payment(String paymentId, String orderId, double amount, boolean success, String failureReason) {
        this.paymentId = paymentId;
        this.orderId = orderId;
        this.amount = amount;
        this.success = success;
        this.failureReason = failureReason;
    }

    public String getPaymentId() { return paymentId; }
    public String getOrderId() { return orderId; }
    public double getAmount() { return amount; }
    public boolean isSuccess() { return success; }
    public String getFailureReason() { return failureReason; }
}
