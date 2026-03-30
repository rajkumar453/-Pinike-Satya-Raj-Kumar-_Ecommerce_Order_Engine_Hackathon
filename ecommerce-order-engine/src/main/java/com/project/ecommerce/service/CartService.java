package com.project.ecommerce.service;

import com.project.ecommerce.audit.AuditLogger;
import com.project.ecommerce.concurrency.StockReservationManager;
import com.project.ecommerce.discount.DiscountService;
import com.project.ecommerce.model.Cart;
import com.project.ecommerce.model.CartItem;
import com.project.ecommerce.model.Product;
import com.project.ecommerce.repository.CartRepository;
import com.project.ecommerce.repository.ProductRepository;

import java.util.Optional;

/**
 * Task 2: Multi-User Cart System
 * Task 3: Real-Time Stock Reservation
 */
public class CartService {
    private static final CartService INSTANCE = new CartService();
    private final CartRepository cartRepository = CartRepository.getInstance();
    private final ProductRepository productRepository = ProductRepository.getInstance();
    private final StockReservationManager reservationManager = StockReservationManager.getInstance();
    private final DiscountService discountService = DiscountService.getInstance();
    private final AuditLogger auditLogger = AuditLogger.getInstance();

    private CartService() {}

    public static CartService getInstance() { return INSTANCE; }

    public boolean addToCart(String userId, String productId, int quantity) {
        if (quantity <= 0) {
            System.out.println("  [CART] Quantity must be positive.");
            return false;
        }

        Optional<Product> opt = productRepository.findById(productId);
        if (opt.isEmpty()) {
            System.out.println("  [CART] Product not found: " + productId);
            return false;
        }

        Product product = opt.get();

        // Task 10: Prevent purchase if stock = 0
        if (product.getAvailableStock() == 0) {
            System.out.println("  [CART] ❌ Product is out of stock: " + product.getName());
            return false;
        }

        // Task 3: Reserve stock
        boolean reserved = reservationManager.reserve(userId, productId, quantity);
        if (!reserved) {
            System.out.println("  [CART] ❌ Cannot add " + quantity + " of " + product.getName()
                    + ". Available: " + product.getAvailableStock());
            return false;
        }

        Cart cart = cartRepository.getOrCreateCart(userId);
        CartItem item = new CartItem(productId, product.getName(), quantity, product.getPrice());
        cart.addItem(item);
        cartRepository.save(cart);

        auditLogger.log(userId + " added " + productId + " qty=" + quantity + " to cart");
        System.out.println("  [CART] ✓ Added " + quantity + "x " + product.getName() + " to cart.");
        return true;
    }

    public boolean removeFromCart(String userId, String productId) {
        Cart cart = cartRepository.getOrCreateCart(userId);
        CartItem item = cart.getItems().get(productId);
        if (item == null) {
            System.out.println("  [CART] Item not found in cart: " + productId);
            return false;
        }
        int qty = item.getQuantity();
        cart.removeItem(productId);
        cartRepository.save(cart);

        // Release reservation
        reservationManager.release(userId, productId, qty);

        auditLogger.log(userId + " removed " + productId + " from cart");
        System.out.println("  [CART] ✓ Removed " + productId + " from cart.");
        return true;
    }

    public boolean updateQuantity(String userId, String productId, int newQuantity) {
        Cart cart = cartRepository.getOrCreateCart(userId);
        CartItem existing = cart.getItems().get(productId);
        if (existing == null) {
            System.out.println("  [CART] Item not in cart: " + productId);
            return false;
        }

        int oldQty = existing.getQuantity();
        int delta = newQuantity - oldQty;

        if (delta > 0) {
            // Need more stock
            boolean reserved = reservationManager.reserve(userId, productId, delta);
            if (!reserved) {
                System.out.println("  [CART] Cannot increase quantity. Insufficient stock.");
                return false;
            }
        } else if (delta < 0) {
            // Release excess
            reservationManager.release(userId, productId, -delta);
        }

        cart.updateQuantity(productId, newQuantity);
        cartRepository.save(cart);
        auditLogger.log(userId + " updated " + productId + " qty=" + oldQty + " -> " + newQuantity);
        System.out.println("  [CART] ✓ Quantity updated to " + newQuantity);
        return true;
    }

    public boolean applyCoupon(String userId, String coupon) {
        if (!discountService.isValidCoupon(coupon)) {
            System.out.println("  [CART] ❌ Invalid coupon code: " + coupon);
            return false;
        }
        Cart cart = cartRepository.getOrCreateCart(userId);
        if (cart.isEmpty()) {
            System.out.println("  [CART] Cart is empty. Add items before applying coupon.");
            return false;
        }
        cart.setAppliedCoupon(coupon.toUpperCase());
        cartRepository.save(cart);
        System.out.println("  [CART] ✓ Coupon '" + coupon.toUpperCase() + "' applied.");
        return true;
    }

    public void viewCart(String userId) {
        Cart cart = cartRepository.getOrCreateCart(userId);
        System.out.println("\n========== CART: " + userId + " ==========");
        if (cart.isEmpty()) {
            System.out.println("  Cart is empty.");
        } else {
            System.out.printf("  %-12s %-20s %-8s %-10s %-12s%n",
                    "Product ID", "Name", "Qty", "Unit(₹)", "Subtotal(₹)");
            System.out.println("  " + "-".repeat(65));
            cart.getItems().values().forEach(item ->
                System.out.printf("  %-12s %-20s %-8d %-10.2f %-12.2f%n",
                        item.getProductId(), item.getProductName(),
                        item.getQuantity(), item.getUnitPrice(), item.getSubtotal())
            );
            System.out.println("  " + "-".repeat(65));

            DiscountService.DiscountResult result = discountService.calculate(cart);
            System.out.printf("  Raw Total:      ₹%.2f%n", result.originalTotal);
            if (result.discountAmount > 0) {
                System.out.println("  Discounts:");
                System.out.print(result.breakdown);
                System.out.printf("  Total Discount: -₹%.2f%n", result.discountAmount);
            }
            System.out.printf("  Final Total:    ₹%.2f%n", result.finalTotal);
            if (cart.getAppliedCoupon() != null) {
                System.out.println("  Coupon Applied: " + cart.getAppliedCoupon());
            }
        }
        System.out.println("============================================");
    }

    public Cart getCart(String userId) {
        return cartRepository.getOrCreateCart(userId);
    }
}
