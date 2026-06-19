package com.dmg.moviebooking.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Catalog repositories grouped in one file for easy navigation.
 */
public final class CatalogRepositories {

    private CatalogRepositories() {
    }

    public interface CityRepository extends JpaRepository<City, Long> {
    }

    public interface TheaterRepository extends JpaRepository<Theater, Long> {
        List<Theater> findByCityId(Long cityId);
    }

    public interface ScreenRepository extends JpaRepository<Screen, Long> {
        List<Screen> findByTheaterId(Long theaterId);
    }

    public interface SeatRepository extends JpaRepository<Seat, Long> {
        List<Seat> findByScreenId(Long screenId);
    }

    public interface MovieRepository extends JpaRepository<Movie, Long> {
    }
}
