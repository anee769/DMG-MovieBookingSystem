package com.dmg.moviebooking.pricing;

import com.dmg.moviebooking.catalog.SeatCategory;
import com.dmg.moviebooking.pricing.PricingRepositories.PricingTierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Computes the price of a single seat for a show by composing the show base
 * price with the applicable seat-category and temporal (weekend) multipliers.
 */
@Service
public class PricingService {

    public static final String WEEKEND_TIER = "WEEKEND";

    private final PricingTierRepository pricingTierRepository;

    public PricingService(PricingTierRepository pricingTierRepository) {
        this.pricingTierRepository = pricingTierRepository;
    }

    /**
     * price = base × categoryMultiplier × (weekend ? weekendMultiplier : 1),
     * rounded to 2 decimals. Missing tiers default to a 1.0 multiplier so the
     * system degrades gracefully if an admin hasn't configured every tier.
     */
    @Transactional(readOnly = true)
    public BigDecimal priceForSeat(BigDecimal basePrice, SeatCategory category, boolean weekend) {
        BigDecimal categoryMultiplier = multiplier(PricingTier.TierType.SEAT_CATEGORY, category.name());
        BigDecimal result = basePrice.multiply(categoryMultiplier);
        if (weekend) {
            result = result.multiply(multiplier(PricingTier.TierType.TEMPORAL, WEEKEND_TIER));
        }
        return result.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal multiplier(PricingTier.TierType type, String name) {
        return pricingTierRepository.findByTypeAndName(type, name)
                .map(PricingTier::getMultiplier)
                .orElse(BigDecimal.ONE);
    }
}
