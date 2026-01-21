package com.truepay.wallet.service;

import com.truepay.wallet.dto.request.CreateWalletRequest;
import com.truepay.wallet.dto.response.BalanceResponse;
import com.truepay.wallet.dto.response.WalletResponse;
import com.truepay.wallet.entity.Account;
import com.truepay.wallet.entity.User;
import com.truepay.wallet.entity.Wallet;
import com.truepay.wallet.enums.WalletStatus;
import com.truepay.wallet.exception.DuplicateResourceException;
import com.truepay.wallet.exception.ResourceNotFoundException;
import com.truepay.wallet.exception.UnauthorizedException;
import com.truepay.wallet.repository.AccountRepository;
import com.truepay.wallet.repository.UserRepository;
import com.truepay.wallet.repository.WalletRepository;
import com.truepay.wallet.util.WalletAddressGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WalletService {

    private final WalletRepository walletRepository;
    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final WalletAddressGenerator walletAddressGenerator;
    private final ModelMapper modelMapper;

    @Transactional
    public WalletResponse createWallet(CreateWalletRequest request) {
        User currentUser = getCurrentUser();
        log.info("Creating new wallet for user: {} with currency: {}", currentUser.getEmail(), request.getCurrency());
        
        Account account = accountRepository.findByUserId(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found for current user"));
        
        // Check if wallet with same currency already exists
        if (walletRepository.existsByAccountIdAndCurrency(account.getId(), request.getCurrency())) {
            throw new DuplicateResourceException("Wallet with currency " + request.getCurrency() + " already exists for this account");
        }
        
        String walletName = request.getName() != null ? request.getName() 
                : request.getCurrency().name() + " Wallet";
        String walletAddress = generateUniqueWalletAddress(request.getCurrency());
        
        Wallet wallet = Wallet.builder()
                .walletAddress(walletAddress)
                .name(walletName)
                .currency(request.getCurrency())
                .balance(BigDecimal.ZERO)
                .status(WalletStatus.ACTIVE)
                .build();
        
        account.addWallet(wallet);
        wallet = walletRepository.save(wallet);
        
        log.info("Wallet created successfully: {} with address: {}", wallet.getId(), walletAddress);
        
        return mapToWalletResponse(wallet);
    }

    public WalletResponse getWalletById(UUID walletId) {
        log.info("Fetching wallet by ID: {}", walletId);
        
        Wallet wallet = walletRepository.findByIdWithAccountAndUser(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "id", walletId));
        
        validateWalletAccess(wallet);
        
        return mapToWalletResponse(wallet);
    }

    public BalanceResponse getWalletBalance(UUID walletId) {
        log.info("Fetching wallet balance for ID: {}", walletId);
        
        Wallet wallet = walletRepository.findByIdWithAccountAndUser(walletId)
                .orElseThrow(() -> new ResourceNotFoundException("Wallet", "id", walletId));
        
        validateWalletAccess(wallet);
        
        return BalanceResponse.builder()
                .walletId(wallet.getId())
                .walletAddress(wallet.getWalletAddress())
                .currency(wallet.getCurrency())
                .balance(wallet.getBalance())
                .asOf(LocalDateTime.now())
                .build();
    }

    public List<WalletResponse> getCurrentUserWallets() {
        User currentUser = getCurrentUser();
        log.info("Fetching wallets for current user: {}", currentUser.getEmail());
        
        List<Wallet> wallets = walletRepository.findByUserId(currentUser.getId());
        
        return wallets.stream()
                .map(this::mapToWalletResponse)
                .collect(Collectors.toList());
    }

    private WalletResponse mapToWalletResponse(Wallet wallet) {
        WalletResponse response = modelMapper.map(wallet, WalletResponse.class);
        response.setAccountId(wallet.getAccount().getId());
        return response;
    }

    private String generateUniqueWalletAddress(com.truepay.wallet.enums.Currency currency) {
        String walletAddress;
        do {
            walletAddress = walletAddressGenerator.generateWalletAddress(currency);
        } while (walletRepository.existsByWalletAddress(walletAddress));
        return walletAddress;
    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void validateWalletAccess(Wallet wallet) {
        User currentUser = getCurrentUser();
        if (!wallet.getAccount().getUser().getId().equals(currentUser.getId()) 
                && !currentUser.getRole().name().equals("ADMIN")) {
            throw new UnauthorizedException("Access denied to this wallet");
        }
    }
}
