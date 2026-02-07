package com.warrantywise.security;

import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.customer.Customer;
import com.warrantywise.customer.CustomerRepository;
import com.warrantywise.security.dto.AuthResponse;
import com.warrantywise.security.dto.LoginRequest;
import com.warrantywise.security.dto.RegisterRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles customer registration and JWT authentication for all application roles.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserAccountRepository userAccountRepository;
    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public AuthResponse registerCustomer(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userAccountRepository.existsByEmailIgnoreCase(normalizedEmail)
                || customerRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with email '" + normalizedEmail + "' already exists.");
        }

        UserAccount account = UserAccount.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName().trim())
                .role(UserRole.CUSTOMER)
                .active(Boolean.TRUE)
                .build();
        UserAccount savedAccount = userAccountRepository.save(account);

        Customer customer = Customer.builder()
                .userAccount(savedAccount)
                .fullName(request.fullName().trim())
                .email(normalizedEmail)
                .phone(request.phone())
                .address(request.address())
                .build();
        customerRepository.save(customer);

        UserPrincipal principal = new UserPrincipal(savedAccount);
        String token = jwtTokenProvider.generateToken(principal);
        return buildAuthResponse(token, principal);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtTokenProvider.generateToken(principal);
        return buildAuthResponse(token, principal);
    }

    private AuthResponse buildAuthResponse(String token, UserPrincipal principal) {
        return new AuthResponse(
                token,
                "Bearer",
                jwtTokenProvider.getExpirationMs(),
                principal.getId(),
                principal.getEmail(),
                principal.getFullName(),
                principal.getRole()
        );
    }
}
