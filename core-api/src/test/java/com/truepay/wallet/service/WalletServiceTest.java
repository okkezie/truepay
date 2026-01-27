package com.truepay.wallet.service;

import com.truepay.wallet.dto.request.CreateWalletRequest;
import com.truepay.wallet.dto.response.BalanceResponse;
import com.truepay.wallet.dto.response.WalletResponse;
import com.truepay.wallet.entity.Account;
import com.truepay.wallet.entity.User;
import com.truepay.wallet.entity.Wallet;
import com.truepay.wallet.enums.Currency;
import com.truepay.wallet.enums.Role;
import com.truepay.wallet.enums.WalletStatus;
import com.truepay.wallet.exception.DuplicateResourceException;
import com.truepay.wallet.exception.ResourceNotFoundException;
import com.truepay.wallet.repository.AccountRepository;
import com.truepay.wallet.repository.UserRepository;
import com.truepay.wallet.repository.WalletRepository;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletAddressGenerator walletAddressGenerator;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private WalletService walletService;

    private User user;
    private Account account;
    private Wallet wallet;
    private UUID walletId;
    private UUID accountId;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        accountId = UUID.randomUUID();
        walletId = UUID.randomUUID();

        user = User.builder()
                .email("test@example.com")
                .firstName("John")
                .lastName("Doe")
                .role(Role.USER)
                .build();
        setId(user, userId);

        account = Account.builder()
                .accountNumber("TRP1234567890")
                .user(user)
                .build();
        setId(account, accountId);

        wallet = Wallet.builder()
                .walletAddress("USD-ABC123")
                .name("USD Wallet")
                .currency(Currency.USD)
                .balance(new BigDecimal("1000.00"))
                .status(WalletStatus.ACTIVE)
                .account(account)
                .build();
        setId(wallet, walletId);

        // Setup security context
        setupSecurityContext("test@example.com");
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

    private void setupSecurityContext(String email) {
        Authentication authentication = mock(Authentication.class);
        SecurityContext securityContext = mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn(email);
        SecurityContextHolder.setContext(securityContext);
    }

    @Test
    void createWallet_shouldCreateNewWallet_whenCurrencyIsUnique() {
        // Given
        CreateWalletRequest request = CreateWalletRequest.builder()
                .currency(Currency.EUR)
                .name("EUR Wallet")
                .build();

        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(accountRepository.findByUserId(userId)).thenReturn(Optional.of(account));
        when(walletRepository.existsByAccountIdAndCurrency(accountId, Currency.EUR)).thenReturn(false);
        when(walletAddressGenerator.generateWalletAddress(Currency.EUR)).thenReturn("EUR-XYZ789");
        when(walletRepository.existsByWalletAddress(anyString())).thenReturn(false);
        when(walletRepository.save(any(Wallet.class))).thenAnswer(i -> i.getArgument(0));
        when(modelMapper.map(any(Wallet.class), eq(WalletResponse.class))).thenReturn(new WalletResponse());

        // When
        WalletResponse response = walletService.createWallet(request);

        // Then
        assertThat(response).isNotNull();
        verify(walletRepository).save(any(Wallet.class));
    }

    @Test
    void createWallet_shouldThrowException_whenCurrencyAlreadyExists() {
        // Given
        CreateWalletRequest request = CreateWalletRequest.builder()
                .currency(Currency.USD)
                .build();

        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(accountRepository.findByUserId(userId)).thenReturn(Optional.of(account));
        when(walletRepository.existsByAccountIdAndCurrency(accountId, Currency.USD)).thenReturn(true);

        // When/Then
        assertThatThrownBy(() -> walletService.createWallet(request))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("USD");
    }

    @Test
    void getWalletById_shouldReturnWallet_whenWalletExists() {
        // Given
        when(walletRepository.findByIdWithAccountAndUser(walletId)).thenReturn(Optional.of(wallet));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(modelMapper.map(any(Wallet.class), eq(WalletResponse.class))).thenReturn(
                WalletResponse.builder()
                        .id(walletId)
                        .walletAddress("USD-ABC123")
                        .currency(Currency.USD)
                        .balance(new BigDecimal("1000.00"))
                        .build()
        );

        // When
        WalletResponse response = walletService.getWalletById(walletId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(walletId);
    }

    @Test
    void getWalletById_shouldThrowException_whenWalletNotFound() {
        // Given
        when(walletRepository.findByIdWithAccountAndUser(walletId)).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> walletService.getWalletById(walletId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getWalletBalance_shouldReturnBalance_whenWalletExists() {
        // Given
        when(walletRepository.findByIdWithAccountAndUser(walletId)).thenReturn(Optional.of(wallet));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));

        // When
        BalanceResponse response = walletService.getWalletBalance(walletId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getBalance()).isEqualTo(new BigDecimal("1000.00"));
        assertThat(response.getCurrency()).isEqualTo(Currency.USD);
    }
}
