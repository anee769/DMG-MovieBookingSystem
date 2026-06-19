package com.dmg.moviebooking.pricing;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public final class PricingRepositories {

    private PricingRepositories() {
    }

    public interface PricingTierRepository extends JpaRepository<PricingTier, Long> {
        Optional<PricingTier> findByTypeAndName(PricingTier.TierType type, String name);

        List<PricingTier> findByType(PricingTier.TierType type);
    }

    public interface DiscountCodeRepository extends JpaRepository<DiscountCode, Long> {
        Optional<DiscountCode> findByCodeIgnoreCase(String code);

        /**
         * Pessimistic lock used when redeeming, so two concurrent bookings cannot
         * both consume the last available use of a capped code.
         */
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        Optional<DiscountCode> findWithLockByCodeIgnoreCase(String code);
    }
}
