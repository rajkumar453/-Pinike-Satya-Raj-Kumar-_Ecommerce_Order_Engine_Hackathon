package com.project.ecommerce.model;

import java.util.concurrent.atomic.AtomicInteger;

public class Product {
    private final String id;
    private final String name;
    private double price;
    private final AtomicInteger stock;
    private final AtomicInteger reservedStock;

    public Product(String id, String name, double price, int stock) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.stock = new AtomicInteger(stock);
        this.reservedStock = new AtomicInteger(0);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getStock() { return stock.get(); }
    public int getReservedStock() { return reservedStock.get(); }
    public int getAvailableStock() { return stock.get() - reservedStock.get(); }

    public void setStock(int newStock) { this.stock.set(newStock); }

    public boolean reserveStock(int qty) {
        while (true) {
            int current = reservedStock.get();
            int available = stock.get() - current;
            if (available < qty) return false;
            if (reservedStock.compareAndSet(current, current + qty)) return true;
        }
    }

    public void releaseReservation(int qty) {
        reservedStock.updateAndGet(v -> Math.max(0, v - qty));
    }

    public void confirmReservation(int qty) {
        stock.updateAndGet(v -> Math.max(0, v - qty));
        reservedStock.updateAndGet(v -> Math.max(0, v - qty));
    }

    public void restoreStock(int qty) {
        stock.addAndGet(qty);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | ₹%.2f | stock=%d reserved=%d available=%d",
                id, name, price, getStock(), getReservedStock(), getAvailableStock());
    }
}
