package com.dmg.moviebooking.catalog;

import com.dmg.moviebooking.catalog.CatalogRepositories.CityRepository;
import com.dmg.moviebooking.catalog.CatalogRepositories.MovieRepository;
import com.dmg.moviebooking.catalog.CatalogRepositories.ScreenRepository;
import com.dmg.moviebooking.catalog.CatalogRepositories.TheaterRepository;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.CityRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.CityResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.MovieRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.MovieResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.RowSpec;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.ScreenRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.ScreenResponse;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.TheaterRequest;
import com.dmg.moviebooking.catalog.dto.CatalogDtos.TheaterResponse;
import com.dmg.moviebooking.common.exception.ApiExceptions.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Admin-facing catalog management plus read access used by browsing. Read
 * methods map to DTOs inside the transaction, so lazy associations are resolved
 * before the persistence context closes (open-in-view is disabled).
 */
@Service
public class CatalogService {

    private final CityRepository cityRepository;
    private final TheaterRepository theaterRepository;
    private final ScreenRepository screenRepository;
    private final MovieRepository movieRepository;

    public CatalogService(CityRepository cityRepository, TheaterRepository theaterRepository,
                          ScreenRepository screenRepository, MovieRepository movieRepository) {
        this.cityRepository = cityRepository;
        this.theaterRepository = theaterRepository;
        this.screenRepository = screenRepository;
        this.movieRepository = movieRepository;
    }

    // ---- Cities ----

    @Transactional
    public CityResponse createCity(CityRequest req) {
        return CityResponse.from(cityRepository.save(new City(req.name(), req.state())));
    }

    @Transactional(readOnly = true)
    public List<CityResponse> listCities() {
        return cityRepository.findAll().stream().map(CityResponse::from).toList();
    }

    /** Internal: fetch the entity (used by other services). */
    @Transactional(readOnly = true)
    public City requireCity(Long id) {
        return cityRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("City not found: " + id));
    }

    // ---- Theaters ----

    @Transactional
    public TheaterResponse createTheater(TheaterRequest req) {
        City city = requireCity(req.cityId());
        return TheaterResponse.from(theaterRepository.save(new Theater(req.name(), req.address(), city)));
    }

    @Transactional(readOnly = true)
    public List<TheaterResponse> listTheatersByCity(Long cityId) {
        return theaterRepository.findByCityId(cityId).stream().map(TheaterResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public Theater requireTheater(Long id) {
        return theaterRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Theater not found: " + id));
    }

    // ---- Screens + seat layout ----

    @Transactional
    public ScreenResponse createScreen(ScreenRequest req) {
        Theater theater = requireTheater(req.theaterId());
        Screen screen = new Screen(req.name(), theater);
        for (RowSpec row : req.rows()) {
            for (int n = 1; n <= row.seats(); n++) {
                screen.addSeat(new Seat(row.rowLabel(), n, row.category()));
            }
        }
        return ScreenResponse.from(screenRepository.save(screen));
    }

    @Transactional(readOnly = true)
    public ScreenResponse getScreen(Long id) {
        return ScreenResponse.from(requireScreen(id));
    }

    @Transactional(readOnly = true)
    public Screen requireScreen(Long id) {
        return screenRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Screen not found: " + id));
    }

    @Transactional(readOnly = true)
    public List<ScreenResponse> listScreensByTheater(Long theaterId) {
        return screenRepository.findByTheaterId(theaterId).stream().map(ScreenResponse::from).toList();
    }

    // ---- Movies ----

    @Transactional
    public MovieResponse createMovie(MovieRequest req) {
        return MovieResponse.from(movieRepository.save(new Movie(req.title(), req.durationMinutes(),
                req.language(), req.genre(), req.rating())));
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> listMovies() {
        return movieRepository.findAll().stream().map(MovieResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public Movie requireMovie(Long id) {
        return movieRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Movie not found: " + id));
    }
}
