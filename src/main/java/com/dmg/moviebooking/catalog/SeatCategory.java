package com.dmg.moviebooking.catalog;

/**
 * Physical seat class. The monetary multiplier for each category is configured
 * by admins as a {@code SEAT_CATEGORY} pricing tier, so prices stay data-driven
 * rather than hard-coded here.
 */
public enum SeatCategory {
    REGULAR,
    PREMIUM,
    VIP
}
