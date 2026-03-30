package com.project.ecommerce.cli;

import com.project.ecommerce.audit.AuditLogger;
import com.project.ecommerce.events.EventBus;
import com.project.ecommerce.fraud.FraudDetectionService;
import com.project.ecommerce.model.Cart;
import com.project.ecommerce.model.OrderStatus;
import com.project.ecommerce.service.*;

import java.util.Scanner;

/**
 * Menu-Driven CLI Application
 * All 14 CLI menu options as specified in the problem statement.
 */
public class CommandLineApp {

    private final ProductService productService = ProductService.getInstance();
    private final CartService cartService = CartService.getInstance();
    private final OrderService orderService = OrderService.getInstance();
    private final PaymentService paymentService = PaymentService.getInstance();
    private final ConcurrencySimulationService concurrencyService = ConcurrencySimulationService.getInstance();
    private final AuditLogger auditLogger = AuditLogger.getInstance();
    private final FraudDetectionService fraudService = FraudDetectionService.getInstance();
    private final Scanner scanner = new Scanner(System.in);

    public void start() {
        printBanner();
        seedSampleData();

        boolean running = true;
        while (running) {
            printMenu();
            String choice = scanner.nextLine().trim();
            System.out.println();

            switch (choice) {
                case "1"  -> handleAddProduct();
                case "2"  -> productService.viewAllProducts();
                case "3"  -> handleAddToCart();
                case "4"  -> handleRemoveFromCart();
                case "5"  -> handleViewCart();
                case "6"  -> handleApplyCoupon();
                case "7"  -> handlePlaceOrder();
                case "8"  -> handleCancelOrder();
                case "9"  -> handleViewOrders();
                case "10" -> productService.showLowStockAlerts();
                case "11" -> handleReturnProduct();
                case "12" -> handleSimulateConcurrentUsers();
                case "13" -> handleViewLogs();
                case "14" -> handleTriggerFailureMode();
                case "0"  -> { System.out.println("  Goodbye! 👋"); running = false; }
                default   -> System.out.println("  ❌ Invalid option. Please try again.");
            }

            if (running) {
                System.out.println("\n  Press Enter to continue...");
                scanner.nextLine();
            }
        }
        scanner.close();
    }

    // ─────────────────────────────────────────────────────────────
    // 1. Add Product
    // ─────────────────────────────────────────────────────────────
    private void handleAddProduct() {
        System.out.println("========== ADD PRODUCT ==========");
        System.out.print("  Product ID   : ");
        String id = scanner.nextLine().trim();
        System.out.print("  Product Name : ");
        String name = scanner.nextLine().trim();
        System.out.print("  Price (₹)    : ");
        double price = parseDouble(scanner.nextLine());
        System.out.print("  Stock        : ");
        int stock = parseInt(scanner.nextLine());
        productService.addProduct(id, name, price, stock);
    }

    // ─────────────────────────────────────────────────────────────
    // 3. Add to Cart
    // ─────────────────────────────────────────────────────────────
    private void handleAddToCart() {
        System.out.println("========== ADD TO CART ==========");
        System.out.print("  User ID     : ");
        String userId = scanner.nextLine().trim();
        productService.viewAllProducts();
        System.out.print("  Product ID  : ");
        String productId = scanner.nextLine().trim();
        System.out.print("  Quantity    : ");
        int qty = parseInt(scanner.nextLine());
        cartService.addToCart(userId, productId, qty);
    }

    // ─────────────────────────────────────────────────────────────
    // 4. Remove from Cart
    // ─────────────────────────────────────────────────────────────
    private void handleRemoveFromCart() {
        System.out.println("========== REMOVE FROM CART ==========");
        System.out.print("  User ID    : ");
        String userId = scanner.nextLine().trim();
        cartService.viewCart(userId);
        System.out.print("  Product ID : ");
        String productId = scanner.nextLine().trim();
        cartService.removeFromCart(userId, productId);
    }

    // ─────────────────────────────────────────────────────────────
    // 5. View Cart
    // ─────────────────────────────────────────────────────────────
    private void handleViewCart() {
        System.out.print("  User ID : ");
        String userId = scanner.nextLine().trim();
        cartService.viewCart(userId);
    }

    // ─────────────────────────────────────────────────────────────
    // 6. Apply Coupon
    // ─────────────────────────────────────────────────────────────
    private void handleApplyCoupon() {
        System.out.println("========== APPLY COUPON ==========");
        System.out.println("  Available coupons: SAVE10 (10% off) | FLAT200 (₹200 off)");
        System.out.print("  User ID     : ");
        String userId = scanner.nextLine().trim();
        System.out.print("  Coupon Code : ");
        String coupon = scanner.nextLine().trim();
        cartService.applyCoupon(userId, coupon);
    }

    // ─────────────────────────────────────────────────────────────
    // 7. Place Order
    // ─────────────────────────────────────────────────────────────
    private void handlePlaceOrder() {
        System.out.println("========== PLACE ORDER ==========");
        System.out.print("  User ID : ");
        String userId = scanner.nextLine().trim();
        Cart cart = cartService.getCart(userId);
        cartService.viewCart(userId);

        if (cart.isEmpty()) {
            System.out.println("  ❌ Cart is empty. Please add items first.");
            return;
        }

        System.out.print("  Confirm order? (yes/no) : ");
        String confirm = scanner.nextLine().trim();
        if (!confirm.equalsIgnoreCase("yes")) {
            System.out.println("  Order cancelled by user.");
            return;
        }

        orderService.placeOrder(userId, cart);
    }

    // ─────────────────────────────────────────────────────────────
    // 8. Cancel Order
    // ─────────────────────────────────────────────────────────────
    private void handleCancelOrder() {
        System.out.println("========== CANCEL ORDER ==========");
        orderService.viewAllOrders();
        System.out.print("  Order ID : ");
        String orderId = scanner.nextLine().trim();
        orderService.cancelOrder(orderId);
    }

    // ─────────────────────────────────────────────────────────────
    // 9. View Orders
    // ─────────────────────────────────────────────────────────────
    private void handleViewOrders() {
        System.out.println("========== VIEW ORDERS ==========");
        System.out.println("  1. All Orders");
        System.out.println("  2. Search by Order ID");
        System.out.println("  3. Filter by Status");
        System.out.print("  Choice : ");
        String choice = scanner.nextLine().trim();

        switch (choice) {
            case "1" -> orderService.viewAllOrders();
            case "2" -> {
                System.out.print("  Order ID : ");
                String oid = scanner.nextLine().trim();
                orderService.viewOrderDetails(oid);
            }
            case "3" -> {
                System.out.println("  Statuses: CREATED | PENDING_PAYMENT | PAID | SHIPPED | DELIVERED | FAILED | CANCELLED");
                System.out.print("  Status : ");
                String s = scanner.nextLine().trim().toUpperCase();
                try {
                    orderService.viewOrdersByStatus(OrderStatus.valueOf(s));
                } catch (IllegalArgumentException e) {
                    System.out.println("  ❌ Invalid status: " + s);
                }
            }
            default -> System.out.println("  Invalid option.");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 11. Return Product
    // ─────────────────────────────────────────────────────────────
    private void handleReturnProduct() {
        System.out.println("========== RETURN PRODUCT ==========");
        System.out.println("  Note: Order must be in DELIVERED status.");
        System.out.print("  Order ID    : ");
        String orderId = scanner.nextLine().trim();
        System.out.print("  Product ID  : ");
        String productId = scanner.nextLine().trim();
        System.out.print("  Return Qty  : ");
        int qty = parseInt(scanner.nextLine());
        orderService.returnProduct(orderId, productId, qty);
    }

    // ─────────────────────────────────────────────────────────────
    // 12. Simulate Concurrent Users
    // ─────────────────────────────────────────────────────────────
    private void handleSimulateConcurrentUsers() {
        System.out.println("========== CONCURRENT USER SIMULATION ==========");
        productService.viewAllProducts();
        System.out.print("  Product ID      : ");
        String productId = scanner.nextLine().trim();
        System.out.print("  Number of Users : ");
        int users = parseInt(scanner.nextLine());
        System.out.print("  Qty Each User   : ");
        int qty = parseInt(scanner.nextLine());
        concurrencyService.simulateConcurrentUsers(productId, users, qty);
    }

    // ─────────────────────────────────────────────────────────────
    // 13. View Logs
    // ─────────────────────────────────────────────────────────────
    private void handleViewLogs() {
        System.out.println("========== VIEW LOGS ==========");
        System.out.println("  1. Audit Logs");
        System.out.println("  2. Event Log");
        System.out.println("  3. Fraud Flagged Users");
        System.out.print("  Choice : ");
        String choice = scanner.nextLine().trim();
        switch (choice) {
            case "1" -> auditLogger.printAllLogs();
            case "2" -> EventBus.getInstance().printProcessedEvents();
            case "3" -> fraudService.printFlaggedUsers();
            default  -> System.out.println("  Invalid option.");
        }
    }

    // ─────────────────────────────────────────────────────────────
    // 14. Trigger Failure Mode
    // ─────────────────────────────────────────────────────────────
    private void handleTriggerFailureMode() {
        System.out.println("========== FAILURE INJECTION ==========");
        boolean current = paymentService.isFailureInjectionEnabled();
        System.out.println("  Failure injection currently: " + (current ? "ENABLED" : "DISABLED"));
        System.out.print("  Toggle? (yes/no) : ");
        String answer = scanner.nextLine().trim();
        if (answer.equalsIgnoreCase("yes")) {
            paymentService.setFailureInjectionEnabled(!current);
        }
    }

    // ─────────────────────────────────────────────────────────────
    // UI Helpers
    // ─────────────────────────────────────────────────────────────
    private void printBanner() {
        System.out.println();
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║     🛒  DISTRIBUTED E-COMMERCE ORDER ENGINE  🛒              ║");
        System.out.println("║                                                              ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");
        System.out.println();
    }

    private void printMenu() {
        System.out.println("\n╔══════════════════ MAIN MENU ══════════════════╗");
        System.out.println("║  1.  Add Product          10. Low Stock Alert  ║");
        System.out.println("║  2.  View Products        11. Return Product   ║");
        System.out.println("║  3.  Add to Cart          12. Simulate Users   ║");
        System.out.println("║  4.  Remove from Cart     13. View Logs        ║");
        System.out.println("║  5.  View Cart            14. Failure Mode     ║");
        System.out.println("║  6.  Apply Coupon          0. Exit             ║");
        System.out.println("║  7.  Place Order                               ║");
        System.out.println("║  8.  Cancel Order                              ║");
        System.out.println("║  9.  View Orders                               ║");
        System.out.println("╚═══════════════════════════════════════════════╝");
        System.out.print("  Enter choice: ");
    }

    private void seedSampleData() {
        System.out.println("   Loading sample product data   ");
        productService.addProduct("1", "iPhone 15 Pro",    129900.00, 10);
        productService.addProduct("2", "Samsung Galaxy S24", 79999.00, 5);
        productService.addProduct("3", "Sony WH-1000XM5",   24990.00, 15);
        productService.addProduct("4", "Apple Watch Ultra",  89900.00, 3);
        productService.addProduct("5", "OnePlus Buds Pro",    5999.00, 4);
        
    }

    private double parseDouble(String s) {
        try { return Double.parseDouble(s.trim()); }
        catch (NumberFormatException e) { return 0.0; }
    }

    private int parseInt(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (NumberFormatException e) { return 0; }
    }
}
