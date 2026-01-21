package com.truepay.wallet.service;

import com.truepay.wallet.dto.request.TransactionFilterRequest;
import com.truepay.wallet.dto.request.TransferRequest;
import com.truepay.wallet.dto.response.TransactionResponse;
import com.truepay.wallet.entity.Transaction;
import com.truepay.wallet.entity.User;
import com.truepay.wallet.entity.Wallet;
import com.truepay.wallet.enums.TransactionStatus;
import com.truepay.wallet.enums.TransactionType;
import com.truepay.wallet.enums.WalletStatus;
import com.truepay.wallet.exception.*;
import com.truepay.wallet.repository.TransactionRepository;
import com.truepay.wallet.repository.UserRepository;
import com.truepay.wallet.repository.WalletRepository;
import com.truepay.wallet.util.TransactionReferenceGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final WalletRepository walletRepository;
    private final UserRepository userRepository;
    private final TransactionReferenceGenerator referenceGenerator;
    private final ModelMapper modelMapper;

    @Transactional
    public TransactionResponse transfer(TransferRequest request) {
        String reference = request.getIdempotencyKey() != null 
                ? request.getIdempotencyKey() 
                : generateUniqueReference();
        
        log.info("Processing transfer request. Reference: {}, Source: {}, Destination: {}, Amount: {}", 
                reference, request.getSourceWalletId(), request.getDestinationWalletId(), request.getAmount());

        // Check for idempotency
        if (request.getIdempotencyKey() != null && transactionRepository.existsByReference(reference)) {
            log.info("Duplicate transfer request detected. Returning existing transaction: {}", reference);
            Transaction existingTransaction = transactionRepository.findByReference(reference)
                    .orElseThrow(() -> new ResourceNotFoundException("Transaction", "reference", reference));
            return mapToTransactionResponse(existingTransaction);
        }

        // Validate same wallet transfer
        if (request.getSourceWalletId().equals(request.getDestinationWalletId())) {
            throw new InvalidOperationException("Cannot transfer to the same wallet");
        }

        // Fetch wallets with pessimistic locking to prevent race conditions
        Wallet sourceWallet = walletRepository.findByIdWithLock(request.getSourceWalletId())
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "id", request.getSourceWalletId()));
        
        Wallet destinationWallet = walletRepository.findByIdWithLock(request.getDestinationWalletId())
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "id", request.getDestinationWalletId()));

        // Validate wallet access (source wallet must belong to current user)
        validateSourceWalletAccess(sourceWallet);

        // Validate wallets are active
        if (sourceWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new InvalidOperationException("Source wallet is not active");
        }
        if (destinationWallet.getStatus() != WalletStatus.ACTIVE) {
            throw new InvalidOperationException("Destination wallet is not active");
        }

        // Validate currency match
        if (sourceWallet.getCurrency() != destinationWallet.getCurrency()) {
            throw new CurrencyMismatchException(sourceWallet.getCurrency(), destinationWallet.getCurrency());
        }

        // Validate sufficient balance
        if (!sourceWallet.hasSufficientBalance(request.getAmount())) {
            throw new InsufficientFundsException(request.getAmount(), sourceWallet.getBalance());
        }

        // Record balances before transfer
        BigDecimal sourceBalanceBefore = sourceWallet.getBalance();
        BigDecimal destinationBalanceBefore = destinationWallet.getBalance();

        // Create transaction record
        Transaction transaction = Transaction.builder()
                .reference(reference)
                .type(TransactionType.TRANSFER)
                .amount(request.getAmount())
                .currency(sourceWallet.getCurrency())
                .description(request.getDescription())
                .status(TransactionStatus.PENDING)
                .sourceWallet(sourceWallet)
                .destinationWallet(destinationWallet)
                .sourceBalanceBefore(sourceBalanceBefore)
                .destinationBalanceBefore(destinationBalanceBefore)
                .build();

        transaction = transactionRepository.save(transaction);

        try {
            // Execute the transfer
            sourceWallet.debit(request.getAmount());
            destinationWallet.credit(request.getAmount());

            // Save updated wallets
            walletRepository.save(sourceWallet);
            walletRepository.save(destinationWallet);

            // Update transaction with new balances
            transaction.setSourceBalanceAfter(sourceWallet.getBalance());
            transaction.setDestinationBalanceAfter(destinationWallet.getBalance());
            transaction.setStatus(TransactionStatus.COMPLETED);
            transaction = transactionRepository.save(transaction);

            log.info("Transfer completed successfully. Reference: {}, Source balance: {} -> {}, Destination balance: {} -> {}",
                    reference, sourceBalanceBefore, sourceWallet.getBalance(), 
                    destinationBalanceBefore, destinationWallet.getBalance());

        } catch (Exception e) {
            log.error("Transfer failed. Reference: {}, Error: {}", reference, e.getMessage());
            transaction.setStatus(TransactionStatus.FAILED);
            transaction.setFailureReason(e.getMessage());
            transactionRepository.save(transaction);
            throw new RuntimeException("Transfer failed: " + e.getMessage(), e);
        }

        return mapToTransactionResponse(transaction);
    }

    public TransactionResponse getTransactionById(UUID transactionId) {
        log.info("Fetching transaction by ID: {}", transactionId);
        
        Transaction transaction = transactionRepository.findByIdWithWallets(transactionId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", "id", transactionId));
        
        validateTransactionAccess(transaction);
        
        return mapToTransactionResponse(transaction);
    }

    public TransactionResponse getTransactionByReference(String reference) {
        log.info("Fetching transaction by reference: {}", reference);
        
        Transaction transaction = transactionRepository.findByReferenceWithWallets(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", "reference", reference));
        
        validateTransactionAccess(transaction);
        
        return mapToTransactionResponse(transaction);
    }

    public Page<TransactionResponse> getTransactionsByWalletId(UUID walletId, TransactionFilterRequest filter, Pageable pageable) {
        log.info("Fetching transactions for wallet: {} with filters", walletId);
        
        Wallet wallet = walletRepository.findByIdWithAccountAndUser(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "id", walletId));
        
        validateWalletAccess(wallet);
        
        Page<Transaction> transactions = transactionRepository.findByWalletIdWithFilters(
                walletId,
                filter.getType(),
                filter.getStatus(),
                filter.getStartDate(),
                filter.getEndDate(),
                pageable
        );
        
        return transactions.map(this::mapToTransactionResponse);
    }

    public Page<TransactionResponse> getTransactionsByAccountId(UUID accountId, TransactionFilterRequest filter, Pageable pageable) {
        log.info("Fetching transactions for account: {} with filters", accountId);
        
        Page<Transaction> transactions = transactionRepository.findByAccountIdWithFilters(
                accountId,
                filter.getType(),
                filter.getStatus(),
                filter.getStartDate(),
                filter.getEndDate(),
                pageable
        );
        
        return transactions.map(this::mapToTransactionResponse);
    }

    private TransactionResponse mapToTransactionResponse(Transaction transaction) {
        TransactionResponse response = new TransactionResponse();
        response.setId(transaction.getId());
        response.setReference(transaction.getReference());
        response.setType(transaction.getType());
        response.setAmount(transaction.getAmount());
        response.setCurrency(transaction.getCurrency());
        response.setDescription(transaction.getDescription());
        response.setStatus(transaction.getStatus());
        response.setFailureReason(transaction.getFailureReason());
        response.setSourceBalanceBefore(transaction.getSourceBalanceBefore());
        response.setSourceBalanceAfter(transaction.getSourceBalanceAfter());
        response.setDestinationBalanceBefore(transaction.getDestinationBalanceBefore());
        response.setDestinationBalanceAfter(transaction.getDestinationBalanceAfter());
        response.setCreatedAt(transaction.getCreatedAt());
        
        if (transaction.getSourceWallet() != null) {
            response.setSourceWalletId(transaction.getSourceWallet().getId());
            response.setSourceWalletAddress(transaction.getSourceWallet().getWalletAddress());
        }
        
        if (transaction.getDestinationWallet() != null) {
            response.setDestinationWalletId(transaction.getDestinationWallet().getId());
            response.setDestinationWalletAddress(transaction.getDestinationWallet().getWalletAddress());
        }
        
        return response;
    }

    private String generateUniqueReference() {
        String reference;
        do {
            reference = referenceGenerator.generateReference();
        } while (transactionRepository.existsByReference(reference));
        return reference;
    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void validateSourceWalletAccess(Wallet wallet) {
        User currentUser = getCurrentUser();
        if (!wallet.getAccount().getUser().getId().equals(currentUser.getId())) {
            throw new UnauthorizedException("You do not have access to this wallet");
        }
    }

    private void validateWalletAccess(Wallet wallet) {
        User currentUser = getCurrentUser();
        if (!wallet.getAccount().getUser().getId().equals(currentUser.getId())
                && !currentUser.getRole().name().equals("ADMIN")) {
            throw new UnauthorizedException("Access denied to this wallet");
        }
    }

    private void validateTransactionAccess(Transaction transaction) {
        User currentUser = getCurrentUser();
        boolean hasAccess = false;
        
        if (transaction.getSourceWallet() != null 
                && transaction.getSourceWallet().getAccount().getUser().getId().equals(currentUser.getId())) {
            hasAccess = true;
        }
        if (transaction.getDestinationWallet() != null 
                && transaction.getDestinationWallet().getAccount().getUser().getId().equals(currentUser.getId())) {
            hasAccess = true;
        }
        if (currentUser.getRole().name().equals("ADMIN")) {
            hasAccess = true;
        }
        
        if (!hasAccess) {
            throw new UnauthorizedException("Access denied to this transaction");
        }
    }
}
