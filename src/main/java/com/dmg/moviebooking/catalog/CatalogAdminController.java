package com.dmg.moviebooking.catalog;

import com.dmg.moviebooking.catalog.dto.CatalogDtos.CityRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.CityResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.MovieRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.MovieResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.ScreenRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.ScreenResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.TheaterRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.TheaterResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin catalog management. Secured to ROLE_ADMIN by the {@code /api/admin/**}
 * rule in {@link com.dmg.moviebooking.config.SecurityConfig}.
 */
@RestController
@RequestMapping("/api/admin/catalog")
@Tag(name = "Admin: Catalog")
public class CatalogAdminController {

    private final CatalogService catalogService;

    public CatalogAdminController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @PostMapping("/cities")
    public ResponseEntity<CityResponse> createCity(@Valid @RequestBody CityRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createCity(req));
    }

    @PostMapping("/theaters")
    public ResponseEntity<TheaterResponse> createTheater(@Valid @RequestBody TheaterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createTheater(req));
    }

    @PostMapping("/screens")
    public ResponseEntity<ScreenResponse> createScreen(@Valid @RequestBody ScreenRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createScreen(req));
    }

    @PostMapping("/movies")
    public ResponseEntity<MovieResponse> createMovie(@Valid @RequestBody MovieRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(catalogService.createMovie(req));
    }
}
