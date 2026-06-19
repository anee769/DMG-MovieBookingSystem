package com.dmg.moviebooking.refund;

import com.dmg.moviebooking.booking.Booking;
import com.dmg.moviebooking.refund.RefundRepositories.RefundRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Computes and records the refund due when a booking is cancelled, applying the
 * show's configured {@link RefundPolicy}. If no policy is attached, nothing is
 * refunded (a zero refund is still recorded for auditability).
 */
@Service
public class RefundService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final RefundRepository refundRepository;

    public RefundService(RefundRepository refundRepository) {
        this.refundRepository = refundRepository;
    }

    @Transactional
    public Refund processCancellation(Booking booking) {
        RefundPolicy policy = booking.getShow().getRefundPolicy();
        long hoursBeforeShow = Math.max(0,
                Duration.between(LocalDateTime.now(), booking.getShow().getStartTime()).toHours());

        BigDecimal percentage = policy != null
                ? policy.refundPercentageFor(hoursBeforeShow)
                : BigDecimal.ZERO;

        BigDecimal amount = booking.getTotalAmount()
                .multiply(percentage)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);

        Refund refund = new Refund(booking, amount, percentage,
                policy != null ? policy.getName() : "NONE");
        return refundRepository.save(refund);
    }
}
