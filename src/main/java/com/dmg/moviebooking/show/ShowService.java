package com.dmg.moviebooking.show;

import com.dmg.moviebooking.catalog.CatalogService;
import com.dmg.moviebooking.catalog.Movie;
import com.dmg.moviebooking.catalog.Screen;
import com.dmg.moviebooking.catalog.Seat;
import com.dmg.moviebooking.common.exception.ApiExceptions.NotFoundException;
import com.dmg.moviebooking.pricing.PricingService;
import com.dmg.moviebooking.refund.RefundPolicy;
import com.dmg.moviebooking.refund.RefundPolicyService;
import com.dmg.moviebooking.show.ShowRepositories.ShowRepository;
import com.dmg.moviebooking.show.ShowRepositories.ShowSeatRepository;
import com.dmg.moviebooking.show.dto.ShowDtos.SeatMapResponse;
import com.dmg.moviebooking.show.dto.ShowDtos.ShowRequest;
import com.dmg.moviebooking.show.dto.ShowDtos.ShowResponse;
import com.dmg.moviebooking.show.dto.ShowDtos.ShowSeatResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Show scheduling and browsing. Creating a show materialises one
 * {@link ShowSeat} per physical seat, with the price locked in from the base
 * price and the configured pricing tiers (seat category + weekend surcharge).
 */
@Service
public class ShowService {

    private final ShowRepository showRepository;
    private final ShowSeatRepository showSeatRepository;
    private final CatalogService catalogService;
    private final RefundPolicyService refundPolicyService;
    private final PricingService pricingService;

    public ShowService(ShowRepository showRepository, ShowSeatRepository showSeatRepository,
                       CatalogService catalogService, RefundPolicyService refundPolicyService,
                       PricingService pricingService) {
        this.showRepository = showRepository;
        this.showSeatRepository = showSeatRepository;
        this.catalogService = catalogService;
        this.refundPolicyService = refundPolicyService;
        this.pricingService = pricingService;
    }

    @Transactional
    public ShowResponse createShow(ShowRequest req) {
        Movie movie = catalogService.requireMovie(req.movieId());
        Screen screen = catalogService.requireScreen(req.screenId());
        LocalDateTime endTime = req.startTime().plusMinutes(movie.getDurationMinutes());

        Show show = new Show(movie, screen, req.startTime(), endTime, req.basePrice());
        if (req.refundPolicyId() != null) {
            RefundPolicy policy = refundPolicyService.require(req.refundPolicyId());
            show.setRefundPolicy(policy);
        }
        Show saved = showRepository.save(show);

        boolean weekend = saved.isWeekend();
        List<ShowSeat> showSeats = screen.getSeats().stream()
                .map(seat -> new ShowSeat(saved, seat,
                        pricingService.priceForSeat(req.basePrice(), seat.getCategory(), weekend)))
                .toList();
        showSeatRepository.saveAll(showSeats);

        return toShowResponse(saved, showSeats.size(), showSeats.size());
    }

    @Transactional(readOnly = true)
    public List<ShowResponse> listByCity(Long cityId) {
        return showRepository
                .findByScreen_Theater_City_IdAndStartTimeAfter(cityId, LocalDateTime.now())
                .stream().map(this::toShowResponseWithCounts).toList();
    }

    @Transactional(readOnly = true)
    public List<ShowResponse> listByMovie(Long movieId) {
        return showRepository.findByMovieIdAndStartTimeAfter(movieId, LocalDateTime.now())
                .stream().map(this::toShowResponseWithCounts).toList();
    }

    @Transactional(readOnly = true)
    public Show requireShow(Long id) {
        return showRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Show not found: " + id));
    }

    @Transactional(readOnly = true)
    public SeatMapResponse seatMap(Long showId) {
        Show show = requireShow(showId);
        List<ShowSeatResponse> seats = showSeatRepository.findByShowId(showId).stream()
                .map(this::toSeatResponse)
                .sorted((a, b) -> {
                    int r = a.rowLabel().compareTo(b.rowLabel());
                    return r != 0 ? r : Integer.compare(a.seatNumber(), b.seatNumber());
                })
                .toList();
        return new SeatMapResponse(showId, show.getMovie().getTitle(), show.getStartTime(), seats);
    }

    // ---- mapping helpers ----

    private ShowSeatResponse toSeatResponse(ShowSeat ss) {
        Seat seat = ss.getSeat();
        return new ShowSeatResponse(ss.getId(), seat.getRowLabel(), seat.getSeatNumber(),
                seat.getCategory(), ss.getPrice(), ss.getStatus());
    }

    private ShowResponse toShowResponseWithCounts(Show show) {
        long total = showSeatRepository.findByShowId(show.getId()).size();
        long available = showSeatRepository.countByShowIdAndStatus(show.getId(),
                ShowSeat.Status.AVAILABLE);
        return toShowResponse(show, available, total);
    }

    private ShowResponse toShowResponse(Show show, long available, long total) {
        Screen screen = show.getScreen();
        return new ShowResponse(
                show.getId(),
                show.getMovie().getTitle(),
                screen.getName(),
                screen.getTheater().getName(),
                screen.getTheater().getCity().getName(),
                show.getStartTime(),
                show.getEndTime(),
                show.getBasePrice(),
                available,
                total);
    }
}
