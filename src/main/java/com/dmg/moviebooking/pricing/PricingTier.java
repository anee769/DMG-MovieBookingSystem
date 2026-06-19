package com.dmg.moviebooking.pricing;

import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Admin-configurable pricing multiplier. Two kinds of tier compose to form a
 * seat's final price:
 * <ul>
 *   <li>{@code SEAT_CATEGORY} — keyed by {@code SeatCategory} name (REGULAR,
 *       PREMIUM, VIP): how much more a premium seat costs vs. the show base.</li>
 *   <li>{@code TEMPORAL} — e.g. WEEKEND: a surcharge applied when the show falls
 *       on a matching day.</li>
 * </ul>
 * Keeping multipliers as data (not code) is what makes "multiple pricing tiers"
 * configurable by admins.
 */
@Entity
@Table(name = "pricing_tier", uniqueConstraints =
        @UniqueConstraint(name = "ux_pricing_tier_type_name", columnNames = {"type", "name"}))
@Getter
@Setter
@NoArgsConstructor
public class PricingTier extends BaseEntity {

    public enum TierType {
        SEAT_CATEGORY,
        TEMPORAL
    }

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TierType type;

    @Column(nullable = false, length = 32)
    private String name;

    /** Multiplier applied to the running price, e.g. 1.50 for premium seats. */
    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal multiplier;

    public PricingTier(TierType type, String name, BigDecimal multiplier) {
        this.type = type;
        this.name = name;
        this.multiplier = multiplier;
    }
}
