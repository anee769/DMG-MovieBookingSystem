package com.dmg.moviebooking.pricing.dto;

import com.dmg.moviebooking.pricing.DiscountCode;
import com.dmg.moviebooking.pricing.PricingTier;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;

public final class PricingDtos {

    private PricingDtos() {
    }

    public record PricingTierRequest(@NotNull PricingTier.TierType type,
                                     @NotBlank String name,
                                     @NotNull @DecimalMin("0.0") BigDecimal multiplier) {
    }

    public record PricingTierResponse(Long id, PricingTier.TierType type, String name,
                                      BigDecimal multiplier) {
        public static PricingTierResponse from(PricingTier t) {
            return new PricingTierResponse(t.getId(), t.getType(), t.getName(), t.getMultiplier());
        }
    }

    public record DiscountCodeRequest(@NotBlank String code,
                                      @NotNull DiscountCode.DiscountType type,
                                      @NotNull @Positive BigDecimal value,
                                      Instant validFrom,
                                      Instant validUntil,
                                      Integer maxRedemptions) {
    }

    public record DiscountCodeResponse(Long id, String code, DiscountCode.DiscountType type,
                                       BigDecimal value, Instant validFrom, Instant validUntil,
                                       Integer maxRedemptions, int timesUsed, boolean active) {
        public static DiscountCodeResponse from(DiscountCode d) {
            return new DiscountCodeResponse(d.getId(), d.getCode(), d.getType(), d.getValue(),
                    d.getValidFrom(), d.getValidUntil(), d.getMaxRedemptions(), d.getTimesUsed(),
                    d.isActive());
        }
    }
}
