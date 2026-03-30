package com.project.ecommerce.model;

public class OrderItem {
    private final String productId;
    private final String productName;
    private final int quantity;
    private final double unitPrice;
    private int returnedQuantity;

    public OrderItem(String productId, String productName, int quantity, double unitPrice) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.returnedQuantity = 0;
    }

    public String getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public int getReturnedQuantity() { return returnedQuantity; }
    public void setReturnedQuantity(int qty) { this.returnedQuantity = qty; }

    @Override
    public String toString() {
        return String.format("  %-12s %-20s qty=%-4d ₹%-10.2f returned=%d",
                productId, productName, quantity, unitPrice, returnedQuantity);
    }
}
