package com.dmg.moviebooking.auth;

import com.dmg.moviebooking.auth.dto.AuthDtos.AuthResponse;
import com.dmg.moviebooking.auth.dto.AuthDtos.LoginRequest;
import com.dmg.moviebooking.auth.dto.AuthDtos.RegisterRequest;
import com.dmg.moviebooking.common.exception.ApiExceptions.ConflictException;
import com.dmg.moviebooking.security.JwtService;
import com.dmg.moviebooking.user.Role;
import com.dmg.moviebooking.user.User;
import com.dmg.moviebooking.user.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    /** Public self-registration always creates a CUSTOMER. Admins are seeded/promoted. */
    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new ConflictException("Email already registered: " + req.email());
        }
        User user = new User(req.email(), passwordEncoder.encode(req.password()),
                req.fullName(), Role.CUSTOMER);
        userRepository.save(user);
        return toResponse(user);
    }

    /** Delegates credential checking to the AuthenticationManager, then mints a token. */
    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email(), req.password()));
        User user = userRepository.findByEmail(req.email()).orElseThrow();
        return toResponse(user);
    }

    private AuthResponse toResponse(User user) {
        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        return new AuthResponse(token, "Bearer", user.getId(), user.getEmail(), user.getRole().name());
    }
}
