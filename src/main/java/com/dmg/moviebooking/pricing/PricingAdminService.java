package com.dmg.moviebooking.pricing;

import com.dmg.moviebooking.common.exception.ApiExceptions.ConflictException;
import com.dmg.moviebooking.pricing.PricingRepositories.DiscountCodeRepository;
import com.dmg.moviebooking.pricing.PricingRepositories.PricingTierRepository;
import com.dmg.moviebooking.pricing.dto.PricingDtos.DiscountCodeRequest;
import com.dmg.moviebooking.pricing.dto.PricingDtos.DiscountCodeResponse;
import com.dmg.moviebooking.pricing.dto.PricingDtos.PricingTierRequest;
import com.dmg.moviebooking.pricing.dto.PricingDtos.PricingTierResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin management of pricing tiers and discount codes. Tiers are upserted by
 * (type, name) so re-configuring a multiplier is idempotent.
 */
@Service
public class PricingAdminService {

    private final PricingTierRepository pricingTierRepository;
    private final DiscountCodeRepository discountCodeRepository;

    public PricingAdminService(PricingTierRepository pricingTierRepository,
                               DiscountCodeRepository discountCodeRepository) {
        this.pricingTierRepository = pricingTierRepository;
        this.discountCodeRepository = discountCodeRepository;
    }

    @Transactional
    public PricingTierResponse upsertTier(PricingTierRequest req) {
        PricingTier tier = pricingTierRepository.findByTypeAndName(req.type(), req.name())
                .orElseGet(() -> new PricingTier(req.type(), req.name(), req.multiplier()));
        tier.setMultiplier(req.multiplier());
        return PricingTierResponse.from(pricingTierRepository.save(tier));
    }

    @Transactional(readOnly = true)
    public List<PricingTierResponse> listTiers() {
        return pricingTierRepository.findAll().stream().map(PricingTierResponse::from).toList();
    }

    @Transactional
    public DiscountCodeResponse createDiscount(DiscountCodeRequest req) {
        discountCodeRepository.findByCodeIgnoreCase(req.code()).ifPresent(d -> {
            throw new ConflictException("Discount code already exists: " + req.code());
        });
        DiscountCode dc = new DiscountCode(req.code(), req.type(), req.value());
        dc.setValidFrom(req.validFrom());
        dc.setValidUntil(req.validUntil());
        dc.setMaxRedemptions(req.maxRedemptions());
        return DiscountCodeResponse.from(discountCodeRepository.save(dc));
    }

    @Transactional(readOnly = true)
    public List<DiscountCodeResponse> listDiscounts() {
        return discountCodeRepository.findAll().stream().map(DiscountCodeResponse::from).toList();
    }
}
