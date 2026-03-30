package com.project.ecommerce.model;

import java.time.LocalDateTime;
import java.util.List;

public class Order {
    private final String orderId;
    private final String userId;
    private final List<OrderItem> items;
    private final double originalTotal;
    private double finalAmount;
    private final String couponApplied;
    private OrderStatus status;
    private final LocalDateTime createdAt;
    private final String idempotencyKey;

    public Order(String orderId, String userId, List<OrderItem> items,
                 double originalTotal, double discountAmount,
                 String couponApplied, String idempotencyKey) {
        this.orderId = orderId;
        this.userId = userId;
        this.items = items;
        this.originalTotal = originalTotal;
        this.finalAmount = Math.max(0, originalTotal - discountAmount);
        this.couponApplied = couponApplied;
        this.status = OrderStatus.CREATED;
        this.createdAt = LocalDateTime.now();
        this.idempotencyKey = idempotencyKey;
    }

    public String getOrderId() { return orderId; }
    public String getUserId() { return userId; }
    public List<OrderItem> getItems() { return items; }
    public double getOriginalTotal() { return originalTotal; }
    public double getFinalAmount() { return finalAmount; }
    public void setFinalAmount(double amt) { this.finalAmount = amt; }
    public String getCouponApplied() { return couponApplied; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getIdempotencyKey() { return idempotencyKey; }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Order ID  : %s%n", orderId));
        sb.append(String.format("User      : %s%n", userId));
        sb.append(String.format("Status    : %s%n", status));
        sb.append(String.format("Created   : %s%n", createdAt));
        sb.append(String.format("Coupon    : %s%n", couponApplied != null ? couponApplied : "-"));
        sb.append(String.format("Original  : ₹%.2f%n", originalTotal));
        sb.append(String.format("Final     : ₹%.2f%n", finalAmount));
        sb.append("Items:%n");
        items.forEach(i -> sb.append(i).append("\n"));
        return sb.toString();
    }
}
