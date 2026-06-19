package com.dmg.moviebooking.show;

import com.dmg.moviebooking.show.dto.ShowDtos.SeatMapResponse;
import com.dmg.moviebooking.show.dto.ShowDtos.ShowResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/shows")
@Tag(name = "Shows: Browse")
public class ShowBrowseController {

    private final ShowService showService;

    public ShowBrowseController(ShowService showService) {
        this.showService = showService;
    }

    @GetMapping
    @Operation(summary = "List upcoming shows filtered by city or movie")
    public List<ShowResponse> shows(@RequestParam(required = false) Long cityId,
                                    @RequestParam(required = false) Long movieId) {
        if (movieId != null) {
            return showService.listByMovie(movieId);
        }
        if (cityId != null) {
            return showService.listByCity(cityId);
        }
        return List.of();
    }

    @GetMapping("/{showId}/seats")
    @Operation(summary = "Seat map for a show with per-seat price and availability")
    public SeatMapResponse seatMap(@PathVariable Long showId) {
        return showService.seatMap(showId);
    }
}
