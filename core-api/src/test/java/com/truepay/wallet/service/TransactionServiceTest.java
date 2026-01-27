package com.truepay.wallet.service;

import com.truepay.wallet.dto.request.TransferRequest;
import com.truepay.wallet.dto.response.TransactionResponse;
import com.truepay.wallet.entity.Account;
import com.truepay.wallet.entity.Transaction;
import com.truepay.wallet.entity.User;
import com.truepay.wallet.entity.Wallet;
import com.truepay.wallet.enums.*;
import com.truepay.wallet.exception.CurrencyMismatchException;
import com.truepay.wallet.exception.InsufficientFundsException;
import com.truepay.wallet.exception.InvalidOperationException;
import com.truepay.wallet.exception.ResourceNotFoundException;
import com.truepay.wallet.repository.TransactionRepository;
import com.truepay.wallet.repository.UserRepository;
import com.truepay.wallet.repository.WalletRepository;
import com.truepay.wallet.util.TransactionReferenceGenerator;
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
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TransactionReferenceGenerator referenceGenerator;

    @Mock
    private ModelMapper modelMapper;

    @InjectMocks
    private TransactionService transactionService;

    private User user;
    private Account account;
    private Wallet sourceWallet;
    private Wallet destinationWallet;
    private UUID sourceWalletId;
    private UUID destinationWalletId;
    private UUID userId;
    private UUID accountId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        accountId = UUID.randomUUID();
        sourceWalletId = UUID.randomUUID();
        destinationWalletId = UUID.randomUUID();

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

        sourceWallet = Wallet.builder()
                .walletAddress("USD-SOURCE")
                .name("Source Wallet")
                .currency(Currency.USD)
                .balance(new BigDecimal("1000.00"))
                .status(WalletStatus.ACTIVE)
                .account(account)
                .build();
        setId(sourceWallet, sourceWalletId);

        destinationWallet = Wallet.builder()
                .walletAddress("USD-DEST")
                .name("Destination Wallet")
                .currency(Currency.USD)
                .balance(new BigDecimal("500.00"))
                .status(WalletStatus.ACTIVE)
                .account(account)
                .build();
        setId(destinationWallet, destinationWalletId);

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
    void transfer_shouldSucceed_whenValidRequest() {
        // Given
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(new BigDecimal("100.00"))
                .description("Test transfer")
                .build();

        when(referenceGenerator.generateReference()).thenReturn("TXN123");
        when(transactionRepository.existsByReference(anyString())).thenReturn(false);
        when(walletRepository.findByIdWithLock(sourceWalletId)).thenReturn(Optional.of(sourceWallet));
        when(walletRepository.findByIdWithLock(destinationWalletId)).thenReturn(Optional.of(destinationWallet));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(i -> {
            Transaction t = i.getArgument(0);
            setId(t, UUID.randomUUID());
            return t;
        });
        when(walletRepository.save(any(Wallet.class))).thenAnswer(i -> i.getArgument(0));

        // When
        TransactionResponse response = transactionService.transfer(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getStatus()).isEqualTo(TransactionStatus.COMPLETED);
        assertThat(sourceWallet.getBalance()).isEqualTo(new BigDecimal("900.00"));
        assertThat(destinationWallet.getBalance()).isEqualTo(new BigDecimal("600.00"));
        verify(walletRepository, times(2)).save(any(Wallet.class));
    }

    @Test
    void transfer_shouldFail_whenInsufficientFunds() {
        // Given
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(new BigDecimal("2000.00"))
                .build();

        when(referenceGenerator.generateReference()).thenReturn("TXN123");
        when(transactionRepository.existsByReference(anyString())).thenReturn(false);
        when(walletRepository.findByIdWithLock(sourceWalletId)).thenReturn(Optional.of(sourceWallet));
        when(walletRepository.findByIdWithLock(destinationWalletId)).thenReturn(Optional.of(destinationWallet));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));

        // When/Then
        assertThatThrownBy(() -> transactionService.transfer(request))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void transfer_shouldFail_whenCurrencyMismatch() {
        // Given
        destinationWallet.setCurrency(Currency.EUR);
        
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(new BigDecimal("100.00"))
                .build();

        when(referenceGenerator.generateReference()).thenReturn("TXN123");
        when(transactionRepository.existsByReference(anyString())).thenReturn(false);
        when(walletRepository.findByIdWithLock(sourceWalletId)).thenReturn(Optional.of(sourceWallet));
        when(walletRepository.findByIdWithLock(destinationWalletId)).thenReturn(Optional.of(destinationWallet));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));

        // When/Then
        assertThatThrownBy(() -> transactionService.transfer(request))
                .isInstanceOf(CurrencyMismatchException.class);
    }

    @Test
    void transfer_shouldFail_whenSameWallet() {
        // Given
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(sourceWalletId)
                .amount(new BigDecimal("100.00"))
                .build();

        when(referenceGenerator.generateReference()).thenReturn("TXN123");
        when(transactionRepository.existsByReference(anyString())).thenReturn(false);

        // When/Then
        assertThatThrownBy(() -> transactionService.transfer(request))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("same wallet");
    }

    @Test
    void transfer_shouldFail_whenWalletNotFound() {
        // Given
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(new BigDecimal("100.00"))
                .build();

        when(referenceGenerator.generateReference()).thenReturn("TXN123");
        when(transactionRepository.existsByReference(anyString())).thenReturn(false);
        when(walletRepository.findByIdWithLock(sourceWalletId)).thenReturn(Optional.empty());

        // When/Then
        assertThatThrownBy(() -> transactionService.transfer(request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void transfer_shouldFail_whenSourceWalletFrozen() {
        // Given
        sourceWallet.setStatus(WalletStatus.FROZEN);
        
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(new BigDecimal("100.00"))
                .build();

        when(referenceGenerator.generateReference()).thenReturn("TXN123");
        when(transactionRepository.existsByReference(anyString())).thenReturn(false);
        when(walletRepository.findByIdWithLock(sourceWalletId)).thenReturn(Optional.of(sourceWallet));
        when(walletRepository.findByIdWithLock(destinationWalletId)).thenReturn(Optional.of(destinationWallet));
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.of(user));

        // When/Then
        assertThatThrownBy(() -> transactionService.transfer(request))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("not active");
    }
}
