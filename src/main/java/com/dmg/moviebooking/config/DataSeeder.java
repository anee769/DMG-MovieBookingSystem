package com.dmg.moviebooking.config;

import com.dmg.moviebooking.catalog.CatalogService;
import com.dmg.moviebooking.catalog.SeatCategory;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.CityRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.CityResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.MovieRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.MovieResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.RowSpec;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.ScreenRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.ScreenResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.TheaterRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.TheaterResponse;
import com.dmg.moviebooking.pricing.DiscountCode;
import com.dmg.moviebooking.pricing.PricingAdminService;
import com.dmg.moviebooking.pricing.PricingTier;
import com.dmg.moviebooking.pricing.dto.PricingDtos.DiscountCodeRequest;
import com.dmg.moviebooking.pricing.dto.PricingDtos.PricingTierRequest;
import com.dmg.moviebooking.refund.RefundPolicyService;
import com.dmg.moviebooking.refund.dto.RefundDtos.RefundPolicyRequest;
import com.dmg.moviebooking.refund.dto.RefundDtos.RefundPolicyResponse;
import com.dmg.moviebooking.refund.dto.RefundDtos.RuleSpec;
import com.dmg.moviebooking.show.ShowService;
import com.dmg.moviebooking.show.dto.ShowDtos.ShowRequest;
import com.dmg.moviebooking.user.Role;
import com.dmg.moviebooking.user.User;
import com.dmg.moviebooking.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static java.time.DayOfWeek.SATURDAY;

/**
 * Seeds an admin account and a small demo catalog on startup so the API is
 * usable immediately. Idempotent: it only runs when the admin user is absent.
 * Controlled by {@code app.seed.enabled}.
 */
@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CatalogService catalogService;
    private final PricingAdminService pricingAdminService;
    private final RefundPolicyService refundPolicyService;
    private final ShowService showService;

    private final boolean seedEnabled;
    private final String adminEmail;
    private final String adminPassword;

    public DataSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder,
                      CatalogService catalogService, PricingAdminService pricingAdminService,
                      RefundPolicyService refundPolicyService, ShowService showService,
                      org.springframework.core.env.Environment env) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.catalogService = catalogService;
        this.pricingAdminService = pricingAdminService;
        this.refundPolicyService = refundPolicyService;
        this.showService = showService;
        this.seedEnabled = Boolean.parseBoolean(env.getProperty("app.seed.enabled", "true"));
        this.adminEmail = env.getProperty("app.seed.admin-email", "admin@dmg.com");
        this.adminPassword = env.getProperty("app.seed.admin-password", "admin123");
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!seedEnabled || userRepository.existsByEmail(adminEmail)) {
            return;
        }
        log.info("Seeding admin user and demo catalog...");

        userRepository.save(new User(adminEmail, passwordEncoder.encode(adminPassword),
                "Platform Admin", Role.ADMIN));

        // Pricing tiers: seat categories + a weekend surcharge.
        pricingAdminService.upsertTier(new PricingTierRequest(
                PricingTier.TierType.SEAT_CATEGORY, SeatCategory.REGULAR.name(), bd("1.00")));
        pricingAdminService.upsertTier(new PricingTierRequest(
                PricingTier.TierType.SEAT_CATEGORY, SeatCategory.PREMIUM.name(), bd("1.50")));
        pricingAdminService.upsertTier(new PricingTierRequest(
                PricingTier.TierType.SEAT_CATEGORY, SeatCategory.VIP.name(), bd("2.00")));
        pricingAdminService.upsertTier(new PricingTierRequest(
                PricingTier.TierType.TEMPORAL, "WEEKEND", bd("1.20")));

        // A sample discount code: 10% off, capped at 100 redemptions.
        pricingAdminService.createDiscount(new DiscountCodeRequest(
                "WELCOME10", DiscountCode.DiscountType.PERCENTAGE, bd("10"), null, null, 100));

        // Standard refund policy: full refund >=48h out, half >=24h, none after.
        RefundPolicyResponse policy = refundPolicyService.create(new RefundPolicyRequest(
                "STANDARD", List.of(
                new RuleSpec(48, bd("100")),
                new RuleSpec(24, bd("50")),
                new RuleSpec(0, bd("0")))));

        // Catalog: city -> theater -> screen (with seat layout) + a movie.
        CityResponse city = catalogService.createCity(new CityRequest("Bengaluru", "Karnataka"));
        TheaterResponse theater = catalogService.createTheater(
                new TheaterRequest("PVR Forum", "Koramangala", city.id()));
        ScreenResponse screen = catalogService.createScreen(new ScreenRequest(
                "Audi 1", theater.id(), List.of(
                new RowSpec("A", 8, SeatCategory.REGULAR),
                new RowSpec("B", 8, SeatCategory.PREMIUM),
                new RowSpec("C", 6, SeatCategory.VIP))));
        MovieResponse movie = catalogService.createMovie(new MovieRequest(
                "Inception", 148, "English", "Sci-Fi", "UA"));

        // A show next Saturday evening (exercises weekend pricing).
        LocalDateTime start = LocalDateTime.now()
                .with(TemporalAdjusters.next(SATURDAY))
                .with(LocalTime.of(18, 0));
        showService.createShow(new ShowRequest(movie.id(), screen.id(), start, bd("200"), policy.id()));

        log.info("Seed complete. Admin login: {} / {}", adminEmail, adminPassword);
    }

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }
}
