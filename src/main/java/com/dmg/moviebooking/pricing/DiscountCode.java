package com.dmg.moviebooking.pricing;

import com.dmg.moviebooking.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * A discount code applied at booking time. Supports either a percentage off or
 * a flat amount off, with an optional validity window and usage cap.
 *
 * <p>{@code timesUsed} is guarded by {@code @Version} so concurrent redemptions
 * cannot push usage past {@code maxRedemptions}.
 */
@Entity
@Table(name = "discount_code")
@Getter
@Setter
@NoArgsConstructor
public class DiscountCode extends BaseEntity {

    public enum DiscountType {
        PERCENTAGE,
        FLAT
    }

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private DiscountType type;

    /** Percentage (0-100) when PERCENTAGE, or a currency amount when FLAT. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal value;

    private Instant validFrom;
    private Instant validUntil;

    /** Null means unlimited redemptions. */
    private Integer maxRedemptions;

    @Column(nullable = false)
    private int timesUsed = 0;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private long version;

    public DiscountCode(String code, DiscountType type, BigDecimal value) {
        this.code = code;
        this.type = type;
        this.value = value;
    }
}
