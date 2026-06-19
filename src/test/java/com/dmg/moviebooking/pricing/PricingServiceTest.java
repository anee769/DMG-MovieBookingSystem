package com.dmg.moviebooking.pricing;

import com.dmg.moviebooking.catalog.SeatCategory;
import com.dmg.moviebooking.pricing.PricingRepositories.PricingTierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PricingServiceTest {

    private PricingTierRepository tierRepository;
    private PricingService pricingService;

    @BeforeEach
    void setUp() {
        tierRepository = mock(PricingTierRepository.class);
        pricingService = new PricingService(tierRepository);
    }

    private void stubTier(PricingTier.TierType type, String name, String multiplier) {
        when(tierRepository.findByTypeAndName(eq(type), eq(name)))
                .thenReturn(Optional.of(new PricingTier(type, name, new BigDecimal(multiplier))));
    }

    @Test
    void appliesSeatCategoryMultiplier() {
        stubTier(PricingTier.TierType.SEAT_CATEGORY, "PREMIUM", "1.50");
        BigDecimal price = pricingService.priceForSeat(new BigDecimal("200"), SeatCategory.PREMIUM, false);
        assertThat(price).isEqualByComparingTo("300.00");
    }

    @Test
    void appliesWeekendSurchargeOnTopOfCategory() {
        stubTier(PricingTier.TierType.SEAT_CATEGORY, "PREMIUM", "1.50");
        stubTier(PricingTier.TierType.TEMPORAL, "WEEKEND", "1.20");
        BigDecimal price = pricingService.priceForSeat(new BigDecimal("200"), SeatCategory.PREMIUM, true);
        // 200 * 1.5 * 1.2 = 360
        assertThat(price).isEqualByComparingTo("360.00");
    }

    @Test
    void missingTierDefaultsToBasePrice() {
        when(tierRepository.findByTypeAndName(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyString())).thenReturn(Optional.empty());
        BigDecimal price = pricingService.priceForSeat(new BigDecimal("150"), SeatCategory.REGULAR, false);
        assertThat(price).isEqualByComparingTo("150.00");
    }
}
