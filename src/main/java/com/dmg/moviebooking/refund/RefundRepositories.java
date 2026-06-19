package com.dmg.moviebooking.refund;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public final class RefundRepositories {

    private RefundRepositories() {
    }

    public interface RefundPolicyRepository extends JpaRepository<RefundPolicy, Long> {
        Optional<RefundPolicy> findByName(String name);
    }

    public interface RefundRepository extends JpaRepository<Refund, Long> {
        Optional<Refund> findByBookingId(Long bookingId);
    }
}
