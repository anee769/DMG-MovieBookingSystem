package com.dmg.moviebooking.payment;

import com.dmg.moviebooking.booking.Booking;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Drives a charge through the {@link PaymentGateway} and records the outcome as
 * a {@link Payment}. Runs inside the caller's (booking) transaction so a failed
 * charge and the booking state stay consistent.
 */
@Service
public class PaymentService {

    private final PaymentGateway paymentGateway;
    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentGateway paymentGateway, PaymentRepository paymentRepository) {
        this.paymentGateway = paymentGateway;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment charge(Booking booking, String method) {
        Payment payment = new Payment(booking, booking.getTotalAmount(), method);
        PaymentGateway.Result result = paymentGateway.charge(booking.getTotalAmount(), method);
        if (result.success()) {
            payment.setStatus(Payment.Status.SUCCESS);
            payment.setTransactionRef(result.transactionRef());
            payment.setPaidAt(Instant.now());
        } else {
            payment.setStatus(Payment.Status.FAILED);
            payment.setTransactionRef(null);
        }
        return paymentRepository.save(payment);
    }

    @Transactional
    public void markRefunded(Long bookingId) {
        paymentRepository.findByBookingId(bookingId).ifPresent(p -> {
            p.setStatus(Payment.Status.REFUNDED);
            paymentRepository.save(p);
        });
    }
}
