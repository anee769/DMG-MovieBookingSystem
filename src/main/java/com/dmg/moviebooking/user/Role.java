package com.dmg.moviebooking.user;

/**
 * Application roles for RBAC. Authorities are exposed to Spring Security as
 * {@code ROLE_ADMIN} / {@code ROLE_CUSTOMER}.
 */
public enum Role {
    ADMIN,
    CUSTOMER
}
