package lk.serendib.foodservice.service;

import lk.serendib.foodservice.domain.Role;
import lk.serendib.foodservice.domain.UserAccount;
import lk.serendib.foodservice.dto.AuthResponse;
import lk.serendib.foodservice.dto.LoginRequest;
import lk.serendib.foodservice.dto.RegisterRestaurantRequest;
import lk.serendib.foodservice.dto.UserProfileDto;
import lk.serendib.foodservice.exception.DuplicateResourceException;
import lk.serendib.foodservice.repository.UserAccountRepository;
import lk.serendib.foodservice.security.JwtService;
import lk.serendib.foodservice.security.UserPrincipal;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UserAccountRepository userAccountRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       JwtService jwtService) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registerRestaurant(RegisterRestaurantRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userAccountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account already exists with email: " + normalizedEmail);
        }

        // Public registration always creates a RESTAURANT account to prevent privilege escalation
        UserAccount saved = userAccountRepository.save(new UserAccount(
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.fullName(),
                Role.RESTAURANT,
                request.restaurantName(),
                request.restaurantCity(),
                null
        ));

        UserPrincipal principal = UserPrincipal.from(saved);
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(), UserProfileDto.from(principal));
    }

    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email().trim().toLowerCase(),
                        request.password()
                )
        );
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtService.generateToken(principal);
        return new AuthResponse(token, "Bearer", jwtService.getExpirationSeconds(), UserProfileDto.from(principal));
    }
}
