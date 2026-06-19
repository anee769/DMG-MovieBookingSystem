package com.dmg.moviebooking.support;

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
import com.dmg.moviebooking.refund.RefundPolicyService;
import com.dmg.moviebooking.refund.dto.RefundDtos.RefundPolicyRequest;
import com.dmg.moviebooking.refund.dto.RefundDtos.RefundPolicyResponse;
import com.dmg.moviebooking.refund.dto.RefundDtos.RuleSpec;
import com.dmg.moviebooking.show.ShowRepositories.ShowSeatRepository;
import com.dmg.moviebooking.show.ShowSeat;
import com.dmg.moviebooking.show.ShowService;
import com.dmg.moviebooking.show.dto.ShowDtos.ShowRequest;
import com.dmg.moviebooking.show.dto.ShowDtos.ShowResponse;
import com.dmg.moviebooking.user.Role;
import com.dmg.moviebooking.user.User;
import com.dmg.moviebooking.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Builds catalog/show/user fixtures for integration tests through the real
 * services, so tests exercise the same code paths as production.
 */
@Component
public class TestDataFactory {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CatalogService catalogService;
    private final ShowService showService;
    private final RefundPolicyService refundPolicyService;
    private final ShowSeatRepository showSeatRepository;
    private final AtomicInteger seq = new AtomicInteger();

    public TestDataFactory(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           CatalogService catalogService, ShowService showService,
                           RefundPolicyService refundPolicyService,
                           ShowSeatRepository showSeatRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.catalogService = catalogService;
        this.showService = showService;
        this.refundPolicyService = refundPolicyService;
        this.showSeatRepository = showSeatRepository;
    }

    public User createCustomer() {
        String email = "user" + seq.incrementAndGet() + "@test.com";
        return userRepository.save(
                new User(email, passwordEncoder.encode("password"), "Test User", Role.CUSTOMER));
    }

    public record ShowFixture(Long showId, List<Long> showSeatIds, Long refundPolicyId) {
    }

    /** Create a show with {@code rows x seatsPerRow} REGULAR seats starting {@code daysAhead}. */
    public ShowFixture createShow(int rows, int seatsPerRow, BigDecimal basePrice, int daysAhead) {
        int n = seq.incrementAndGet();
        CityResponse city = catalogService.createCity(new CityRequest("City" + n, "State"));
        TheaterResponse theater = catalogService.createTheater(
                new TheaterRequest("Theater" + n, "Addr", city.id()));

        RowSpec[] specs = new RowSpec[rows];
        for (int r = 0; r < rows; r++) {
            specs[r] = new RowSpec(String.valueOf((char) ('A' + r)), seatsPerRow, SeatCategory.REGULAR);
        }
        ScreenResponse screen = catalogService.createScreen(
                new ScreenRequest("Screen" + n, theater.id(), List.of(specs)));
        MovieResponse movie = catalogService.createMovie(
                new MovieRequest("Movie" + n, 120, "English", "Drama", "UA"));

        RefundPolicyResponse policy = refundPolicyService.create(new RefundPolicyRequest(
                "Policy" + n, List.of(
                new RuleSpec(48, new BigDecimal("100")),
                new RuleSpec(24, new BigDecimal("50")),
                new RuleSpec(0, new BigDecimal("0")))));

        LocalDateTime start = LocalDateTime.now().plusDays(daysAhead).withHour(18).withMinute(0);
        ShowResponse show = showService.createShow(
                new ShowRequest(movie.id(), screen.id(), start, basePrice, policy.id()));

        List<Long> seatIds = showSeatRepository.findByShowId(show.id()).stream()
                .map(ShowSeat::getId)
                .sorted()
                .toList();
        return new ShowFixture(show.id(), seatIds, policy.id());
    }
}
