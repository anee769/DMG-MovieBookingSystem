package com.dmg.moviebooking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the Movie Ticket Booking System.
 *
 * <p>{@code @EnableScheduling} drives the seat-hold expiry sweeper and the
 * show-reminder dispatcher. {@code @EnableAsync} lets notifications be sent
 * off the request thread so they never block the booking flow.
 */
@SpringBootApplication
@EnableScheduling
@EnableAsync
// Repositories are grouped as nested interfaces (e.g. CatalogRepositories.CityRepository),
// so Spring Data must be told to consider nested repository interfaces.
@EnableJpaRepositories(considerNestedRepositories = true)
public class MovieBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(MovieBookingApplication.class, args);
    }
}
