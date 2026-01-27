package com.truepay.wallet.service;

import com.truepay.wallet.dto.request.AccountUpdateRequest;
import com.truepay.wallet.dto.response.AccountResponse;
import com.truepay.wallet.dto.response.WalletResponse;
import com.truepay.wallet.entity.Account;
import com.truepay.wallet.entity.User;
import com.truepay.wallet.entity.Wallet;
import com.truepay.wallet.enums.AccountStatus;
import com.truepay.wallet.enums.Currency;
import com.truepay.wallet.enums.Role;
import com.truepay.wallet.enums.WalletStatus;
import com.truepay.wallet.exception.ResourceNotFoundException;
import com.truepay.wallet.repository.AccountRepository;
import com.truepay.wallet.repository.UserRepository;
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
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private AccountService accountService;

    private User user;
    private Account account;
    private Wallet wallet;
    private UUID userId;
    private UUID accountId;
    private UUID walletId;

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

        wallet = Wallet.builder()
                .walletAddress("USD-ABC123")
                .name("USD Wallet")
                .currency(Currency.USD)
                .balance(new BigDecimal("1000.00"))
                .status(WalletStatus.ACTIVE)
                .build();
        setId(wallet, walletId);

        account = Account.builder()
                .accountNumber("TRP1234567890")
                .phoneNumber("+1234567890")
                .address("123 Main St")
                .status(AccountStatus.ACTIVE)
                .user(user)
                .wallets(new ArrayList<>())
                .build();
        setId(account, accountId);
        
        account.getWallets().add(wallet);
        wallet.setAccount(account);

        setupSecurityContext("test@example.com");
        
        // Setup ModelMapper mock to return WalletResponse
        WalletResponse walletResponse = WalletResponse.builder()
                .id(walletId)
                .walletAddress("USD-ABC123")
                .name("USD Wallet")
                .currency(Currency.USD)
                .balance(new BigDecimal("1000.00"))
                .status(WalletStatus.ACTIVE)
                .build();
        when(modelMapper.map(any(Wallet.class), eq(WalletResponse.class))).thenReturn(walletResponse);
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
    void getAccountById_shouldReturnAccount_whenAccountExists() {
        // Given
        when(accountRepository.findByIdWithWallets(accountId)).thenReturn(Optional.of(account));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));

        // When
        AccountResponse response = accountService.getAccountById(accountId);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo(accountId);
        assertThat(response.getAccountNumber()).isEqualTo("TRP1234567890");
        assertThat(response.getWallets()).hasSize(1);
    }

    @Test
    void getAccountById_shouldThrowException_whenAccountNotFound() {
        // Given
        when(accountRepository.findByIdWithWallets(accountId)).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> accountService.getAccountById(accountId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getCurrentUserAccount_shouldReturnAccount_whenUserHasAccount() {
        // Given
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(accountRepository.findByUserIdWithWallets(userId)).thenReturn(Optional.of(account));

        // When
        AccountResponse response = accountService.getCurrentUserAccount();

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void updateAccount_shouldUpdateFields_whenValidRequest() {
        // Given
        AccountUpdateRequest request = AccountUpdateRequest.builder()
                .firstName("UpdatedFirst")
                .lastName("UpdatedLast")
                .phoneNumber("+9876543210")
                .address("456 New St")
                .build();

        when(accountRepository.findByIdWithUser(accountId)).thenReturn(Optional.of(account));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(accountRepository.save(any(Account.class))).thenReturn(account);

        // When
        AccountResponse response = accountService.updateAccount(accountId, request);

        // Then
        assertThat(response).isNotNull();
        verify(userRepository).save(any(User.class));
        verify(accountRepository).save(any(Account.class));
    }

    @Test
    void updateAccount_shouldOnlyUpdateProvidedFields() {
        // Given
        AccountUpdateRequest request = AccountUpdateRequest.builder()
                .firstName("UpdatedFirst")
                .build();

        when(accountRepository.findByIdWithUser(accountId)).thenReturn(Optional.of(account));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);
        when(accountRepository.save(any(Account.class))).thenReturn(account);

        // When
        accountService.updateAccount(accountId, request);

        // Then
        verify(userRepository).save(argThat(savedUser -> 
                savedUser.getFirstName().equals("UpdatedFirst") && 
                savedUser.getLastName().equals("Doe") // Original value preserved
        ));
    }
}
