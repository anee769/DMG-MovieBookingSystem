package com.dmg.moviebooking.pricing;

import com.dmg.moviebooking.pricing.dto.PricingDtos.DiscountCodeRequest;
import com.dmg.moviebooking.pricing.dto.PricingDtos.DiscountCodeResponse;
import com.dmg.moviebooking.pricing.dto.PricingDtos.PricingTierRequest;
import com.dmg.moviebooking.pricing.dto.PricingDtos.PricingTierResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/pricing")
@Tag(name = "Admin: Pricing")
public class PricingAdminController {

    private final PricingAdminService pricingAdminService;

    public PricingAdminController(PricingAdminService pricingAdminService) {
        this.pricingAdminService = pricingAdminService;
    }

    @PutMapping("/tiers")
    public ResponseEntity<PricingTierResponse> upsertTier(@Valid @RequestBody PricingTierRequest req) {
        return ResponseEntity.ok(pricingAdminService.upsertTier(req));
    }

    @GetMapping("/tiers")
    public List<PricingTierResponse> tiers() {
        return pricingAdminService.listTiers();
    }

    @PostMapping("/discounts")
    public ResponseEntity<DiscountCodeResponse> createDiscount(
            @Valid @RequestBody DiscountCodeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pricingAdminService.createDiscount(req));
    }

    @GetMapping("/discounts")
    public List<DiscountCodeResponse> discounts() {
        return pricingAdminService.listDiscounts();
    }
}
