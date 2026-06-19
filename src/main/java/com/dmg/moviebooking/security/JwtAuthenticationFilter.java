package com.dmg.moviebooking.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Reads a {@code Bearer} token, validates it, and populates the security
 * context. Invalid/expired tokens are simply ignored here — downstream
 * authorization rules then reject the (anonymous) request.
 *
 * <p>The authentication is written through the {@link SecurityContextHolderStrategy}
 * by replacing the context with a fresh one. This guarantees the authorization
 * and exception-translation filters observe the same authentication, so an
 * authenticated-but-unauthorized caller is correctly reported as 403 (not 401).
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final AppUserDetailsService userDetailsService;
    private final SecurityContextHolderStrategy contextHolderStrategy =
            SecurityContextHolder.getContextHolderStrategy();

    public JwtAuthenticationFilter(JwtService jwtService, AppUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader(HEADER);
        if (header != null && header.startsWith(PREFIX)
                && contextHolderStrategy.getContext().getAuthentication() == null) {
            String token = header.substring(PREFIX.length());
            try {
                String email = jwtService.parse(token).getSubject();
                UserDetails principal = userDetailsService.loadUserByUsername(email);
                var auth = new UsernamePasswordAuthenticationToken(
                        principal, null, principal.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContext context = contextHolderStrategy.createEmptyContext();
                context.setAuthentication(auth);
                contextHolderStrategy.setContext(context);
            } catch (JwtException | IllegalArgumentException ex) {
                // Malformed/expired token -> leave unauthenticated.
                contextHolderStrategy.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
