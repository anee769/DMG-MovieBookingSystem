package com.dmg.moviebooking.show;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public final class ShowRepositories {

    private ShowRepositories() {
    }

    public interface ShowRepository extends JpaRepository<Show, Long> {

        List<Show> findByScreen_Theater_City_IdAndStartTimeAfter(Long cityId, LocalDateTime after);

        List<Show> findByMovieIdAndStartTimeAfter(Long movieId, LocalDateTime after);
    }

    public interface ShowSeatRepository extends JpaRepository<ShowSeat, Long> {

        List<ShowSeat> findByShowId(Long showId);

        long countByShowIdAndStatus(Long showId, ShowSeat.Status status);

        /**
         * Fetch the requested show seats under a pessimistic write lock, ordered
         * by id. The deterministic ordering means concurrent bookings acquire
         * locks in the same sequence, which avoids deadlocks when seat sets
         * overlap. This is the core of double-allocation prevention.
         */
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("select ss from ShowSeat ss where ss.show.id = :showId "
                + "and ss.id in :seatIds order by ss.id")
        List<ShowSeat> lockSeats(@Param("showId") Long showId,
                                 @Param("seatIds") List<Long> seatIds);
    }
}
