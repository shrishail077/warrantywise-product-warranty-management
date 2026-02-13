package com.warrantywise.security;

import com.warrantywise.common.exception.DuplicateResourceException;
import com.warrantywise.customer.Customer;
import com.warrantywise.customer.CustomerRepository;
import com.warrantywise.security.dto.AuthResponse;
import com.warrantywise.security.dto.LoginRequest;
import com.warrantywise.security.dto.RegisterRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserAccountRepository userAccountRepository;
    @Mock
    private CustomerRepository customerRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    @Test
    void registerCustomer_shouldCreateCustomerAndReturnJwtToken() {
        RegisterRequest request = new RegisterRequest(
                "Aarav Sharma",
                "Aarav@Example.com",
                "Secret@123",
                "+91-9876543210",
                "Bengaluru"
        );
        UUID userId = UUID.randomUUID();
        UserAccount savedAccount = UserAccount.builder()
                .id(userId)
                .email("aarav@example.com")
                .passwordHash("hashed")
                .fullName("Aarav Sharma")
                .role(UserRole.CUSTOMER)
                .active(true)
                .build();

        when(userAccountRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(customerRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret@123")).thenReturn("hashed");
        when(userAccountRepository.save(any(UserAccount.class))).thenReturn(savedAccount);
        when(jwtTokenProvider.generateToken(any(UserPrincipal.class))).thenReturn("jwt-token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.registerCustomer(request);

        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.email()).isEqualTo("aarav@example.com");
        assertThat(response.role()).isEqualTo(UserRole.CUSTOMER);

        ArgumentCaptor<Customer> customerCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(customerCaptor.capture());
        assertThat(customerCaptor.getValue().getEmail()).isEqualTo("aarav@example.com");
    }

    @Test
    void registerCustomer_shouldRejectDuplicateEmail() {
        RegisterRequest request = new RegisterRequest(
                "Aarav Sharma",
                "aarav@example.com",
                "Secret@123",
                null,
                null
        );
        when(userAccountRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.registerCustomer(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void login_shouldAuthenticateAndReturnJwtToken() {
        LoginRequest request = new LoginRequest("Aarav@Example.com", "Secret@123");
        UserAccount account = UserAccount.builder()
                .id(UUID.randomUUID())
                .email("aarav@example.com")
                .passwordHash("hashed")
                .fullName("Aarav Sharma")
                .role(UserRole.CUSTOMER)
                .active(true)
                .build();
        UserPrincipal principal = new UserPrincipal(account);
        Authentication authentication = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(jwtTokenProvider.generateToken(principal)).thenReturn("login-jwt");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(3600000L);

        AuthResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("login-jwt");
        assertThat(response.userId()).isEqualTo(account.getId());
        assertThat(response.role()).isEqualTo(UserRole.CUSTOMER);
    }
}
