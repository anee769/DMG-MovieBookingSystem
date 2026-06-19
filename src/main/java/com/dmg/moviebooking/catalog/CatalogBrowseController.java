package com.dmg.moviebooking.catalog;

import com.dmg.moviebooking.catalog.dto.CatalogDtos.CityResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.MovieResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.ScreenResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.TheaterResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only catalog browsing for any authenticated user.
 */
@RestController
@RequestMapping("/api/catalog")
@Tag(name = "Catalog: Browse")
public class CatalogBrowseController {

    private final CatalogService catalogService;

    public CatalogBrowseController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/cities")
    public List<CityResponse> cities() {
        return catalogService.listCities();
    }

    @GetMapping("/cities/{cityId}/theaters")
    public List<TheaterResponse> theaters(@PathVariable Long cityId) {
        return catalogService.listTheatersByCity(cityId);
    }

    @GetMapping("/theaters/{theaterId}/screens")
    public List<ScreenResponse> screens(@PathVariable Long theaterId) {
        return catalogService.listScreensByTheater(theaterId);
    }

    @GetMapping("/screens/{screenId}")
    public ScreenResponse screen(@PathVariable Long screenId) {
        return catalogService.getScreen(screenId);
    }

    @GetMapping("/movies")
    public List<MovieResponse> movies() {
        return catalogService.listMovies();
    }
}
