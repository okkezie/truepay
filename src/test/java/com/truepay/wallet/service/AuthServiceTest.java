package com.truepay.wallet.service;

import com.truepay.wallet.dto.request.LoginRequest;
import com.truepay.wallet.dto.request.RegisterRequest;
import com.truepay.wallet.dto.response.AuthResponse;
import com.truepay.wallet.dto.response.RegistrationResponse;
import com.truepay.wallet.entity.Account;
import com.truepay.wallet.entity.User;
import com.truepay.wallet.enums.Currency;
import com.truepay.wallet.enums.Role;
import com.truepay.wallet.exception.DuplicateResourceException;
import com.truepay.wallet.exception.InvalidOperationException;
import com.truepay.wallet.exception.UnauthorizedException;
import com.truepay.wallet.repository.AccountRepository;
import com.truepay.wallet.repository.UserRepository;
import com.truepay.wallet.security.JwtService;
import com.truepay.wallet.util.AccountNumberGenerator;
import com.truepay.wallet.util.WalletAddressGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private AccountNumberGenerator accountNumberGenerator;

    @Mock
    private WalletAddressGenerator walletAddressGenerator;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User user;
    private User verifiedUser;
    private Account account;
    private UUID userId;
    private UUID accountId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        accountId = UUID.randomUUID();

        registerRequest = RegisterRequest.builder()
                .email("test@example.com")
                .password("password123")
                .firstName("John")
                .lastName("Doe")
                .phoneNumber("+1234567890")
                .address("123 Test St")
                .initialWalletCurrency(Currency.USD)
                .walletName("My USD Wallet")
                .build();

        loginRequest = LoginRequest.builder()
                .email("test@example.com")
                .password("password123")
                .build();

        user = User.builder()
                .email("test@example.com")
                .password("encodedPassword")
                .firstName("John")
                .lastName("Doe")
                .role(Role.USER)
                .enabled(true)
                .emailVerified(false)
                .build();
        setId(user, userId);

        verifiedUser = User.builder()
                .email("test@example.com")
                .password("encodedPassword")
                .firstName("John")
                .lastName("Doe")
                .role(Role.USER)
                .enabled(true)
                .emailVerified(true)
                .build();
        setId(verifiedUser, userId);

        account = Account.builder()
                .accountNumber("TRP1234567890")
                .user(user)
                .build();
        setId(account, accountId);
        user.setAccount(account);
        verifiedUser.setAccount(account);
    }

    private void setId(Object entity, UUID id) {
        try {
            var idField = entity.getClass().getSuperclass().getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(entity, id);
        } catch (Exception e) {
            // Ignore
        }
    }

    @Test
    void register_shouldCreateNewUser_withoutToken() {
        // Given
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(accountRepository.existsByAccountNumber(anyString())).thenReturn(false);
        when(accountNumberGenerator.generateAccountNumber()).thenReturn("TRP1234567890");
        when(walletAddressGenerator.generateWalletAddress(any(Currency.class))).thenReturn("USD-ABC123");
        when(accountRepository.save(any())).thenReturn(account);

        // When
        RegistrationResponse response = authService.register(registerRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getAccountId()).isEqualTo(accountId);
        assertThat(response.getMessage()).contains("verify your email");
        assertThat(response.getUser()).isNotNull();
        assertThat(response.getUser().isEmailVerified()).isFalse();
        verify(userRepository).save(any(User.class));
        verify(accountRepository).save(any());
        // Verify JWT token is NOT generated
        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void register_shouldThrowException_whenEmailAlreadyExists() {
        // Given
        when(userRepository.existsByEmail(anyString())).thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("email");

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_shouldReturnToken_whenEmailIsVerified() {
        // Given
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(null);
        when(userRepository.findByEmailWithAccount(anyString())).thenReturn(Optional.of(verifiedUser));
        when(jwtService.generateToken(any(User.class))).thenReturn("jwt-token");
        when(jwtService.getExpirationTime()).thenReturn(86400000L);

        // When
        AuthResponse response = authService.login(loginRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getAccountId()).isEqualTo(accountId);
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void login_shouldThrowException_whenEmailIsNotVerified() {
        // Given
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
                .thenReturn(null);
        when(userRepository.findByEmailWithAccount(anyString())).thenReturn(Optional.of(user));

        // When/Then
        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Email not verified");

        verify(jwtService, never()).generateToken(any(User.class));
    }

    @Test
    void verifyEmail_shouldVerifyEmail_whenTokenIsValid() {
        // Given
        String token = "valid-token";
        user.setEmailVerificationToken(token);
        user.setEmailVerificationTokenExpiry(LocalDateTime.now().plusHours(1));
        when(userRepository.findByEmailVerificationToken(token)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        // When
        authService.verifyEmail(token);

        // Then
        verify(userRepository).save(argThat(savedUser -> 
                savedUser.isEmailVerified() && savedUser.getEmailVerificationToken() == null
        ));
    }

    @Test
    void verifyEmail_shouldThrowException_whenTokenIsExpired() {
        // Given
        String token = "expired-token";
        user.setEmailVerificationToken(token);
        user.setEmailVerificationTokenExpiry(LocalDateTime.now().minusHours(1));
        when(userRepository.findByEmailVerificationToken(token)).thenReturn(Optional.of(user));

        // When/Then
        assertThatThrownBy(() -> authService.verifyEmail(token))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("expired");
    }

    @Test
    void verifyEmail_shouldThrowException_whenAlreadyVerified() {
        // Given
        String token = "valid-token";
        verifiedUser.setEmailVerificationToken(token);
        verifiedUser.setEmailVerificationTokenExpiry(LocalDateTime.now().plusHours(1));
        when(userRepository.findByEmailVerificationToken(token)).thenReturn(Optional.of(verifiedUser));

        // When/Then
        assertThatThrownBy(() -> authService.verifyEmail(token))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("already verified");
    }

    @Test
    void resendVerificationEmail_shouldGenerateNewToken_whenUserNotVerified() {
        // Given
        user.setEmailVerified(false);
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        // When
        authService.resendVerificationEmail("test@example.com");

        // Then
        verify(userRepository).save(argThat(savedUser -> 
                savedUser.getEmailVerificationToken() != null && 
                savedUser.getEmailVerificationTokenExpiry() != null
        ));
    }

    @Test
    void resendVerificationEmail_shouldThrowException_whenAlreadyVerified() {
        // Given
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(verifiedUser));

        // When/Then
        assertThatThrownBy(() -> authService.resendVerificationEmail("test@example.com"))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("already verified");
    }
}
