package com.project.ecommerce.service;

import com.project.ecommerce.concurrency.ProductLockManager;
import com.project.ecommerce.model.Product;
import com.project.ecommerce.repository.ProductRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Task 4: Concurrency Simulation
 * Task 20: Microservice Simulation (Product/Cart/Order/Payment services decoupled)
 */
public class ConcurrencySimulationService {
    private static final ConcurrencySimulationService INSTANCE = new ConcurrencySimulationService();
    private final ProductRepository productRepository = ProductRepository.getInstance();
    private final ProductLockManager lockManager = ProductLockManager.getInstance();
    private final CartService cartService = CartService.getInstance();
    private final OrderService orderService = OrderService.getInstance();

    private ConcurrencySimulationService() {}

    public static ConcurrencySimulationService getInstance() { return INSTANCE; }

    /**
     * Simulate N users trying to add stock=5 product simultaneously.
     * Only users that fit within stock should succeed.
     */
    public void simulateConcurrentUsers(String productId, int numUsers, int quantityEach) {
        Optional<Product> opt = productRepository.findById(productId);
        if (opt.isEmpty()) {
            System.out.println("  [CONCURRENCY] Product not found: " + productId);
            return;
        }

        Product product = opt.get();
        System.out.println("\n  ===== CONCURRENCY SIMULATION =====");
        System.out.println("  Product: " + product.getName() + " | Available Stock: " + product.getAvailableStock());
        System.out.println("  Users: " + numUsers + " | Each trying to add: " + quantityEach);
        System.out.println("  Only " + (product.getAvailableStock() / quantityEach) + " user(s) can succeed.");
        System.out.println("  ==================================\n");

        ExecutorService executor = Executors.newFixedThreadPool(numUsers);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(numUsers);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);
        List<Future<Boolean>> futures = new ArrayList<>();

        for (int i = 1; i <= numUsers; i++) {
            final String userId = "SIM_USER_" + i;
            futures.add(executor.submit(() -> {
                try {
                    startLatch.await(); // All threads start simultaneously
                    System.out.println("  [SIM] " + userId + " attempting to add " + quantityEach + "x " + productId);
                    boolean success = cartService.addToCart(userId, productId, quantityEach);
                    if (success) {
                        successCount.incrementAndGet();
                        System.out.println("  [SIM] ✓ " + userId + " SUCCESS");
                    } else {
                        failCount.incrementAndGet();
                        System.out.println("  [SIM] ✗ " + userId + " FAILED (stock unavailable)");
                    }
                    return success;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return false;
                } finally {
                    doneLatch.countDown();
                }
            }));
        }

        startLatch.countDown(); // Fire!

        try {
            doneLatch.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        executor.shutdown();

        System.out.println("\n  ===== SIMULATION RESULTS =====");
        System.out.println("  ✓ Successful reservations: " + successCount.get());
        System.out.println("  ✗ Failed reservations:     " + failCount.get());
        System.out.println("  Product available stock now: " + product.getAvailableStock());
        System.out.println("  ===============================");
    }
}
