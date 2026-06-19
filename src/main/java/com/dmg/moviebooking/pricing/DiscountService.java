package com.dmg.moviebooking.pricing;

import com.dmg.moviebooking.common.exception.ApiExceptions.BadRequestException;
import com.dmg.moviebooking.common.exception.ApiExceptions.NotFoundException;
import com.dmg.moviebooking.pricing.PricingRepositories.DiscountCodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

/**
 * Validates and redeems discount codes. Redemption takes a pessimistic lock and
 * is intended to run inside the booking-confirmation transaction so a capped
 * code is never over-redeemed under concurrency.
 */
@Service
public class DiscountService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final DiscountCodeRepository discountCodeRepository;

    public DiscountService(DiscountCodeRepository discountCodeRepository) {
        this.discountCodeRepository = discountCodeRepository;
    }

    /** Compute the discount amount for {@code subtotal} without consuming a use. */
    @Transactional(readOnly = true)
    public BigDecimal quoteDiscount(String code, BigDecimal subtotal) {
        DiscountCode dc = discountCodeRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new NotFoundException("Unknown discount code: " + code));
        validateUsable(dc);
        return discountAmount(dc, subtotal);
    }

    /**
     * Re-validate under lock, consume one use, and return the discount amount.
     * Call within the confirmation transaction.
     */
    @Transactional
    public BigDecimal redeem(String code, BigDecimal subtotal) {
        DiscountCode dc = discountCodeRepository.findWithLockByCodeIgnoreCase(code)
                .orElseThrow(() -> new NotFoundException("Unknown discount code: " + code));
        validateUsable(dc);
        if (dc.getMaxRedemptions() != null && dc.getTimesUsed() >= dc.getMaxRedemptions()) {
            throw new BadRequestException("Discount code fully redeemed: " + code);
        }
        dc.setTimesUsed(dc.getTimesUsed() + 1);
        return discountAmount(dc, subtotal);
    }

    private void validateUsable(DiscountCode dc) {
        if (!dc.isActive()) {
            throw new BadRequestException("Discount code is not active: " + dc.getCode());
        }
        Instant now = Instant.now();
        if (dc.getValidFrom() != null && now.isBefore(dc.getValidFrom())) {
            throw new BadRequestException("Discount code is not yet valid: " + dc.getCode());
        }
        if (dc.getValidUntil() != null && now.isAfter(dc.getValidUntil())) {
            throw new BadRequestException("Discount code has expired: " + dc.getCode());
        }
        if (dc.getMaxRedemptions() != null && dc.getTimesUsed() >= dc.getMaxRedemptions()) {
            throw new BadRequestException("Discount code fully redeemed: " + dc.getCode());
        }
    }

    /** Discount never exceeds the subtotal (no negative totals). */
    private BigDecimal discountAmount(DiscountCode dc, BigDecimal subtotal) {
        BigDecimal raw = switch (dc.getType()) {
            case PERCENTAGE -> subtotal.multiply(dc.getValue()).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            case FLAT -> dc.getValue();
        };
        return raw.min(subtotal).setScale(2, RoundingMode.HALF_UP);
    }
}
