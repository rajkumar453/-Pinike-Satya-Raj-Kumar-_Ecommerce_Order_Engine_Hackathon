package com.project.ecommerce.service;

import com.project.ecommerce.audit.AuditLogger;
import com.project.ecommerce.model.Product;
import com.project.ecommerce.repository.ProductRepository;
import com.project.ecommerce.util.Constants;

import java.util.Collection;
import java.util.Optional;

/**
 * Task 1: Product Management
 * Task 10: Inventory Alert System
 */
public class ProductService {
    private static final ProductService INSTANCE = new ProductService();
    private final ProductRepository productRepository = ProductRepository.getInstance();
    private final AuditLogger auditLogger = AuditLogger.getInstance();

    private ProductService() {}

    public static ProductService getInstance() { return INSTANCE; }

    public boolean addProduct(String id, String name, double price, int stock) {
        if (id == null || id.isBlank()) {
            System.out.println("  [PRODUCT] Product ID cannot be empty.");
            return false;
        }
        if (price < 0) {
            System.out.println("  [PRODUCT] Price cannot be negative.");
            return false;
        }
        if (stock < 0) {
            System.out.println("  [PRODUCT] Stock cannot be negative.");
            return false;
        }
        if (productRepository.exists(id)) {
            System.out.println("  [PRODUCT] Product ID already exists: " + id);
            return false;
        }
        Product product = new Product(id, name, price, stock);
        productRepository.save(product);
        auditLogger.log("Product added: " + id + " | " + name + " | price=₹" + price + " | stock=" + stock);
        System.out.println("  [PRODUCT] ✓ Product added successfully: " + product);
        return true;
    }

    public boolean updateStock(String productId, int additionalStock) {
        Optional<Product> opt = productRepository.findById(productId);
        if (opt.isEmpty()) {
            System.out.println("  [PRODUCT] Product not found: " + productId);
            return false;
        }
        Product product = opt.get();
        int newStock = product.getStock() + additionalStock;
        if (newStock < 0) {
            System.out.println("  [PRODUCT] Stock cannot go negative. Current: " + product.getStock());
            return false;
        }
        product.setStock(newStock);
        auditLogger.log("Stock updated for " + productId + " | delta=" + additionalStock + " | newStock=" + newStock);
        System.out.println("  [PRODUCT] ✓ Stock updated. " + productId + " new stock: " + newStock);
        return true;
    }

    public void viewAllProducts() {
        Collection<Product> products = productRepository.findAll();
        System.out.println("\n========== ALL PRODUCTS ==========");
        if (products.isEmpty()) {
            System.out.println("  No products available.");
        } else {
            System.out.printf("  %-12s %-20s %-10s %-8s %-10s %-10s%n",
                    "ID", "Name", "Price(₹)", "Stock", "Reserved", "Available");
            System.out.println("  " + "-".repeat(74));
            products.forEach(p -> System.out.printf("  %-12s %-20s %-10.2f %-8d %-10d %-10d%n",
                    p.getId(), p.getName(), p.getPrice(), p.getStock(),
                    p.getReservedStock(), p.getAvailableStock()));
        }
        System.out.println("==================================");
    }

    public Optional<Product> findById(String productId) {
        return productRepository.findById(productId);
    }

    /** Task 10: Low stock alert */
    public void showLowStockAlerts() {
        System.out.println("\n========== LOW STOCK ALERTS ==========");
        Collection<Product> products = productRepository.findAll();
        boolean anyLow = false;
        for (Product p : products) {
            if (p.getAvailableStock() <= Constants.LOW_STOCK_THRESHOLD) {
                String status = p.getAvailableStock() == 0 ? "  ❌ OUT OF STOCK" : "  ⚠ LOW STOCK";
                System.out.printf("%s | %-12s %-20s available=%d%n",
                        status, p.getId(), p.getName(), p.getAvailableStock());
                anyLow = true;
            }
        }
        if (!anyLow) System.out.println("  ✓ All products have sufficient stock.");
        System.out.println("======================================");
    }
}
