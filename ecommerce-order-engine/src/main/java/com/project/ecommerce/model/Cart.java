package com.project.ecommerce.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class Cart {
    private final String userId;
    private final Map<String, CartItem> items = new LinkedHashMap<>();
    private String appliedCoupon;

    public Cart(String userId) { this.userId = userId; }

    public String getUserId() { return userId; }
    public Map<String, CartItem> getItems() { return items; }
    public String getAppliedCoupon() { return appliedCoupon; }
    public void setAppliedCoupon(String coupon) { this.appliedCoupon = coupon; }
    public boolean isEmpty() { return items.isEmpty(); }

    public void addItem(CartItem item) {
        items.merge(item.getProductId(), item, (existing, newItem) -> {
            existing.setQuantity(existing.getQuantity() + newItem.getQuantity());
            return existing;
        });
    }

    public void removeItem(String productId) { items.remove(productId); }

    public void updateQuantity(String productId, int newQty) {
        CartItem item = items.get(productId);
        if (item != null) item.setQuantity(newQty);
    }

    public double getRawTotal() {
        return items.values().stream().mapToDouble(CartItem::getSubtotal).sum();
    }

    public void clear() {
        items.clear();
        appliedCoupon = null;
    }
}
