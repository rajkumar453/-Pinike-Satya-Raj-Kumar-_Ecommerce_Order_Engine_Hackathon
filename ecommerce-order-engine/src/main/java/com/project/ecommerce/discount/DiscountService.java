package com.project.ecommerce.discount;

import com.project.ecommerce.model.Cart;
import com.project.ecommerce.model.CartItem;
import com.project.ecommerce.util.Constants;

/**
 * Task 9: Discount & Coupon Engine
 */
public class DiscountService {
    private static final DiscountService INSTANCE = new DiscountService();

    private DiscountService() {}

    public static DiscountService getInstance() { return INSTANCE; }

    public static class DiscountResult {
        public final double originalTotal;
        public final double discountAmount;
        public final double finalTotal;
        public final String breakdown;

        public DiscountResult(double originalTotal, double discountAmount, String breakdown) {
            this.originalTotal = originalTotal;
            this.discountAmount = discountAmount;
            this.finalTotal = Math.max(0, originalTotal - discountAmount);
            this.breakdown = breakdown;
        }
    }

    public DiscountResult calculate(Cart cart) {
        double total = cart.getRawTotal();
        double totalDiscount = 0;
        StringBuilder breakdown = new StringBuilder();

        // Rule 1: Total > ₹1000 → 10% discount
        if (total > Constants.BULK_DISCOUNT_MIN_TOTAL) {
            double d = total * Constants.BULK_DISCOUNT_RATE;
            totalDiscount += d;
            breakdown.append(String.format("  Bulk discount (10%% on total > ₹1000): -₹%.2f\n", d));
        }

        // Rule 2: Quantity > 3 for same product → extra 5%
        for (CartItem item : cart.getItems().values()) {
            if (item.getQuantity() > Constants.QUANTITY_DISCOUNT_THRESHOLD) {
                double d = item.getSubtotal() * Constants.QUANTITY_DISCOUNT_RATE;
                totalDiscount += d;
                breakdown.append(String.format("  Quantity discount (5%% on %s qty>3): -₹%.2f\n",
                        item.getProductName(), d));
            }
        }

        // Rule 3: Coupon codes
        String coupon = cart.getAppliedCoupon();
        if (coupon != null) {
            if (coupon.equalsIgnoreCase(Constants.COUPON_SAVE10)) {
                double d = total * Constants.COUPON_SAVE10_RATE;
                totalDiscount += d;
                breakdown.append(String.format("  Coupon SAVE10 (10%% off): -₹%.2f\n", d));
            } else if (coupon.equalsIgnoreCase(Constants.COUPON_FLAT200)) {
                double d = Math.min(Constants.COUPON_FLAT200_AMOUNT, total);
                totalDiscount += d;
                breakdown.append(String.format("  Coupon FLAT200 (₹200 off): -₹%.2f\n", d));
            }
        }

        // Avoid invalid combinations: cap discount at 50% of total
        if (totalDiscount > total * 0.5) {
            totalDiscount = total * 0.5;
            breakdown.append("  [Discount capped at 50% of total]\n");
        }

        return new DiscountResult(total, totalDiscount, breakdown.toString());
    }

    public boolean isValidCoupon(String coupon) {
        return coupon != null &&
                (coupon.equalsIgnoreCase(Constants.COUPON_SAVE10) ||
                 coupon.equalsIgnoreCase(Constants.COUPON_FLAT200));
    }
}
