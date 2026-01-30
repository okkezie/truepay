package com.truepay.wallet.service;

import com.truepay.wallet.dto.request.AccountUpdateRequest;
import com.truepay.wallet.dto.response.AccountResponse;
import com.truepay.wallet.dto.response.WalletResponse;
import com.truepay.wallet.entity.Account;
import com.truepay.wallet.entity.User;
import com.truepay.wallet.exception.ResourceNotFoundException;
import com.truepay.wallet.exception.UnauthorizedException;
import com.truepay.wallet.repository.AccountRepository;
import com.truepay.wallet.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserRepository userRepository;
    private final ModelMapper modelMapper;

    public AccountResponse getAccountById(UUID accountId) {
        log.info("Fetching account by ID: {}", accountId);
        
        Account account = accountRepository.findByIdWithWallets(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", "id", accountId));
        
        validateAccountAccess(account);
        
        return mapToAccountResponse(account);
    }

    public AccountResponse getCurrentUserAccount() {
        User currentUser = getCurrentUser();
        log.info("Fetching account for current user: {}", currentUser.getEmail());
        
        Account account = accountRepository.findByUserIdWithWallets(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Account not found for current user"));
        
        return mapToAccountResponse(account);
    }

    @Transactional
    public AccountResponse updateAccount(UUID accountId, AccountUpdateRequest request) {
        log.info("Updating account: {}", accountId);
        
        Account account = accountRepository.findByIdWithUser(accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Account", "id", accountId));
        
        validateAccountAccess(account);
        
        User user = account.getUser();
        
        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }
        if (request.getPhoneNumber() != null) {
            account.setPhoneNumber(request.getPhoneNumber());
        }
        if (request.getAddress() != null) {
            account.setAddress(request.getAddress());
        }
        
        userRepository.save(user);
        account = accountRepository.save(account);
        
        log.info("Account updated successfully: {}", accountId);
        
        return mapToAccountResponse(account);
    }

    private AccountResponse mapToAccountResponse(Account account) {
        List<WalletResponse> walletResponses = account.getWallets().stream()
                .map(wallet -> {
                    WalletResponse response = modelMapper.map(wallet, WalletResponse.class);
                    response.setAccountId(account.getId());
                    return response;
                })
                .collect(Collectors.toList());

        User user = account.getUser();
        
        return AccountResponse.builder()
                .id(account.getId())
                .accountNumber(account.getAccountNumber())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(account.getPhoneNumber())
                .address(account.getAddress())
                .status(account.getStatus())
                .createdAt(account.getCreatedAt())
                .updatedAt(account.getUpdatedAt())
                .wallets(walletResponses)
                .build();
    }

    private User getCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private void validateAccountAccess(Account account) {
        User currentUser = getCurrentUser();
        if (!account.getUser().getId().equals(currentUser.getId()) 
                && !currentUser.getRole().name().equals("ADMIN")) {
            throw new UnauthorizedException("Access denied to this account");
        }
    }
}
