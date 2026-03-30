package com.project.ecommerce.service;

import com.project.ecommerce.audit.AuditLogger;
import com.project.ecommerce.concurrency.StockReservationManager;
import com.project.ecommerce.discount.DiscountService;
import com.project.ecommerce.events.EventBus;
import com.project.ecommerce.fraud.FraudDetectionService;
import com.project.ecommerce.model.*;
import com.project.ecommerce.repository.OrderRepository;
import com.project.ecommerce.rollback.TransactionManager;
import com.project.ecommerce.state.OrderStateMachine;
import com.project.ecommerce.util.IdGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Task 5:  Order Placement Engine (atomic, all-or-nothing)
 * Task 7:  Transaction Rollback System
 * Task 8:  Order State Machine
 * Task 11: Order Management
 * Task 12: Order Cancellation Engine
 * Task 13: Return & Refund System
 * Task 19: Idempotency Handling
 */
public class OrderService {
    private static final OrderService INSTANCE = new OrderService();

    private final OrderRepository orderRepository = OrderRepository.getInstance();
    private final StockReservationManager reservationManager = StockReservationManager.getInstance();
    private final DiscountService discountService = DiscountService.getInstance();
    private final PaymentService paymentService = PaymentService.getInstance();
    private final FraudDetectionService fraudService = FraudDetectionService.getInstance();
    private final EventBus eventBus = EventBus.getInstance();
    private final AuditLogger auditLogger = AuditLogger.getInstance();

    private OrderService() {}

    public static OrderService getInstance() { return INSTANCE; }

    /**
     * Task 5 + 7 + 8 + 19: Place order atomically with rollback on failure
     */
    public Optional<Order> placeOrder(String userId, Cart cart) {
        System.out.println("\n  [ORDER] Starting order placement for user: " + userId);

        // Task 19: Idempotency check
        String idempotencyKey = userId + ":" + cart.getRawTotal() + ":" + cart.getItems().size();
        if (orderRepository.isIdempotencyKeyUsed(idempotencyKey)) {
            System.out.println("  [IDEMPOTENCY] ⚠ Duplicate order detected! Ignoring repeated request.");
            auditLogger.log("[IDEMPOTENCY] Duplicate order blocked for " + userId);
            return Optional.empty();
        }

        if (cart.isEmpty()) {
            System.out.println("  [ORDER] ❌ Cart is empty. Cannot place order.");
            return Optional.empty();
        }

        TransactionManager tx = new TransactionManager();

        // Step 1: Validate cart & calculate discount
        System.out.println("  [ORDER] Step 1: Validating cart...");
        DiscountService.DiscountResult discountResult = discountService.calculate(cart);
        System.out.printf("  [ORDER]   Raw Total: ₹%.2f | Discount: ₹%.2f | Final: ₹%.2f%n",
                discountResult.originalTotal, discountResult.discountAmount, discountResult.finalTotal);

        // Step 2: Lock & confirm stock for all cart items
        System.out.println("  [ORDER] Step 2: Locking stock...");
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem cartItem : cart.getItems().values()) {
            boolean confirmed = reservationManager.confirm(cartItem.getProductId(), cartItem.getQuantity());
            if (!confirmed) {
                System.out.println("  [ORDER] ❌ Stock locking failed for: " + cartItem.getProductId());
                tx.rollback();
                return Optional.empty();
            }
            // Register rollback: restore stock if something later fails
            final String pid = cartItem.getProductId();
            final int qty = cartItem.getQuantity();
            tx.addRollbackAction("Restore stock for " + pid + " qty=" + qty,
                    () -> reservationManager.restore(pid, qty));

            orderItems.add(new OrderItem(cartItem.getProductId(), cartItem.getProductName(),
                    cartItem.getQuantity(), cartItem.getUnitPrice()));
        }
        auditLogger.log("Stock locked for order by " + userId);

        // Step 3: Create order record
        System.out.println("  [ORDER] Step 3: Creating order...");
        String orderId = IdGenerator.generateOrderId();
        Order order = new Order(orderId, userId, orderItems,
                discountResult.originalTotal, discountResult.discountAmount,
                cart.getAppliedCoupon(), idempotencyKey);

        // Transition: CREATED → PENDING_PAYMENT
        OrderStateMachine.transition(order, OrderStatus.PENDING_PAYMENT);
        orderRepository.save(order);

        tx.addRollbackAction("Delete order " + orderId, () -> {
            order.setStatus(OrderStatus.FAILED);
            auditLogger.log("[ROLLBACK] Order " + orderId + " marked FAILED");
        });

        eventBus.publish(EventBus.EventType.ORDER_CREATED, "orderId=" + orderId + " user=" + userId);
        auditLogger.log("ORDER_" + orderId + " created for " + userId);

        // Step 4: Process payment
        System.out.println("  [ORDER] Step 4: Processing payment...");
        Payment payment = paymentService.processPayment(orderId, discountResult.finalTotal);

        if (!payment.isSuccess()) {
            // Task 7: Payment failed → rollback all steps
            System.out.println("  [ORDER] ❌ Payment failed. Initiating rollback...");
            OrderStateMachine.transition(order, OrderStatus.FAILED);
            tx.rollback();
            eventBus.publish(EventBus.EventType.PAYMENT_FAILED, "orderId=" + orderId);
            return Optional.empty();
        }

        // Transition: PENDING_PAYMENT → PAID
        OrderStateMachine.transition(order, OrderStatus.PAID);
        orderRepository.save(order);
        eventBus.publish(EventBus.EventType.PAYMENT_SUCCESS, "orderId=" + orderId + " amount=₹" + discountResult.finalTotal);
        eventBus.publish(EventBus.EventType.INVENTORY_UPDATED, "order=" + orderId);

        // Step 5: Clear cart
        System.out.println("  [ORDER] Step 5: Clearing cart...");
        cart.clear();

        // Task 17: Fraud detection
        fraudService.checkAndFlag(userId, discountResult.finalTotal);

        tx.commit();
        auditLogger.log("ORDER_" + orderId + " completed successfully | final=₹" + discountResult.finalTotal);
        System.out.println("\n  [ORDER] ✓ Order placed successfully!");
        System.out.println("  [ORDER]   Order ID: " + orderId);
        System.out.printf("  [ORDER]   Final Amount: ₹%.2f%n", discountResult.finalTotal);

        return Optional.of(order);
    }

    /**
     * Task 12: Order Cancellation Engine
     */
    public boolean cancelOrder(String orderId) {
        Optional<Order> opt = orderRepository.findById(orderId);
        if (opt.isEmpty()) {
            System.out.println("  [CANCEL] Order not found: " + orderId);
            return false;
        }

        Order order = opt.get();

        // Edge case: cannot cancel already cancelled order
        if (order.getStatus() == OrderStatus.CANCELLED) {
            System.out.println("  [CANCEL] ❌ Order is already cancelled: " + orderId);
            return false;
        }

        // State machine check
        if (!OrderStateMachine.canTransition(order.getStatus(), OrderStatus.CANCELLED)) {
            System.out.println("  [CANCEL] ❌ Cannot cancel order in state: " + order.getStatus());
            OrderStateMachine.printValidTransitions(order.getStatus());
            return false;
        }

        // Restore stock
        for (OrderItem item : order.getItems()) {
            reservationManager.restore(item.getProductId(), item.getQuantity() - item.getReturnedQuantity());
        }

        OrderStateMachine.transition(order, OrderStatus.CANCELLED);
        orderRepository.save(order);
        eventBus.publish(EventBus.EventType.ORDER_CANCELLED, "orderId=" + orderId);
        auditLogger.log("ORDER_" + orderId + " cancelled by user | stock restored");
        System.out.println("  [CANCEL] ✓ Order " + orderId + " cancelled and stock restored.");
        return true;
    }

    /**
     * Task 13: Return & Refund System (partial return)
     */
    public boolean returnProduct(String orderId, String productId, int returnQty) {
        Optional<Order> opt = orderRepository.findById(orderId);
        if (opt.isEmpty()) {
            System.out.println("  [RETURN] Order not found: " + orderId);
            return false;
        }

        Order order = opt.get();
        if (order.getStatus() != OrderStatus.DELIVERED) {
            System.out.println("  [RETURN] ❌ Can only return DELIVERED orders. Current status: " + order.getStatus());
            return false;
        }

        Optional<OrderItem> itemOpt = order.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst();

        if (itemOpt.isEmpty()) {
            System.out.println("  [RETURN] Product not found in order: " + productId);
            return false;
        }

        OrderItem item = itemOpt.get();
        int returnable = item.getQuantity() - item.getReturnedQuantity();
        if (returnQty <= 0 || returnQty > returnable) {
            System.out.println("  [RETURN] ❌ Invalid return quantity. Returnable: " + returnable);
            return false;
        }

        // Update returned quantity
        item.setReturnedQuantity(item.getReturnedQuantity() + returnQty);

        // Restore stock
        reservationManager.restore(productId, returnQty);

        // Recalculate order total
        double refundAmount = item.getUnitPrice() * returnQty;
        order.setFinalAmount(order.getFinalAmount() - refundAmount);

        orderRepository.save(order);
        auditLogger.log("RETURN | order=" + orderId + " product=" + productId
                + " qty=" + returnQty + " refund=₹" + refundAmount);
        System.out.printf("  [RETURN] ✓ Returned %d unit(s) of %s. Refund: ₹%.2f%n",
                returnQty, item.getProductName(), refundAmount);
        return true;
    }

    /**
     * Task 11: Order Management - view all orders
     */
    public void viewAllOrders() {
        List<Order> orders = orderRepository.findAll();
        System.out.println("\n========== ALL ORDERS ==========");
        if (orders.isEmpty()) {
            System.out.println("  No orders yet.");
        } else {
            orders.forEach(o -> System.out.printf("  %-12s %-10s %-12s %-10s ₹%-10.2f%n",
                    o.getOrderId(), o.getUserId(), o.getStatus(), o.getCouponApplied() != null ? o.getCouponApplied() : "-",
                    o.getFinalAmount()));
        }
        System.out.println("=================================");
    }

    public void viewOrdersByStatus(OrderStatus status) {
        List<Order> orders = orderRepository.findByStatus(status);
        System.out.println("\n========== ORDERS [" + status + "] ==========");
        if (orders.isEmpty()) {
            System.out.println("  No orders with status: " + status);
        } else {
            orders.forEach(o -> System.out.println("  " + o));
        }
        System.out.println("===========================================");
    }

    public Optional<Order> findById(String orderId) {
        return orderRepository.findById(orderId);
    }

    public void viewOrderDetails(String orderId) {
        Optional<Order> opt = orderRepository.findById(orderId);
        if (opt.isEmpty()) {
            System.out.println("  Order not found: " + orderId);
            return;
        }
        System.out.println("\n========== ORDER DETAILS ==========");
        System.out.println(opt.get());
        System.out.println("===================================");
    }

    /**
     * Advance order status (for demo: PAID→SHIPPED, SHIPPED→DELIVERED)
     */
    public boolean advanceOrderStatus(String orderId, OrderStatus newStatus) {
        Optional<Order> opt = orderRepository.findById(orderId);
        if (opt.isEmpty()) {
            System.out.println("  Order not found: " + orderId);
            return false;
        }
        Order order = opt.get();
        boolean success = OrderStateMachine.transition(order, newStatus);
        if (success) {
            orderRepository.save(order);
            auditLogger.log("ORDER_" + orderId + " status -> " + newStatus);
        }
        return success;
    }
}
