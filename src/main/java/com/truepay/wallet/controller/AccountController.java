package com.truepay.wallet.controller;

import com.truepay.wallet.dto.request.AccountUpdateRequest;
import com.truepay.wallet.dto.response.AccountResponse;
import com.truepay.wallet.dto.response.ApiResponse;
import com.truepay.wallet.dto.response.Link;
import com.truepay.wallet.dto.response.WalletResponse;
import com.truepay.wallet.service.AccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/accounts")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Account Management", description = "Account management APIs")
public class AccountController {

    private static final String BASE_URL = "/api/v1";
    
    private final AccountService accountService;

    @GetMapping("/me")
    @Operation(summary = "Get current user's account", 
               description = "Retrieves the account details of the currently authenticated user with linked wallets")
    public ResponseEntity<ApiResponse<AccountResponse>> getCurrentUserAccount() {
        log.info("Fetching current user's account");
        AccountResponse response = accountService.getCurrentUserAccount();
        
        ApiResponse<AccountResponse> apiResponse = ApiResponse.success("Account retrieved successfully", response)
                .addLink(Link.self(BASE_URL + "/accounts/me"))
                .addLink("account", BASE_URL + "/accounts/" + response.getId())
                .addLink("update", BASE_URL + "/accounts/" + response.getId(), "PUT")
                .addLink("wallets", BASE_URL + "/wallets")
                .addLink("create-wallet", BASE_URL + "/wallets", "POST")
                .addLink("transactions", BASE_URL + "/transactions/account/" + response.getId());
        
        // Add links to individual wallets
        if (response.getWallets() != null) {
            for (WalletResponse wallet : response.getWallets()) {
                apiResponse.addLink("wallet:" + wallet.getCurrency(), BASE_URL + "/wallets/" + wallet.getId());
            }
        }
        
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/{accountId}")
    @Operation(summary = "Get account by ID", 
               description = "Retrieves account details by account ID with linked wallets")
    public ResponseEntity<ApiResponse<AccountResponse>> getAccountById(
            @Parameter(description = "Account ID") @PathVariable UUID accountId) {
        log.info("Fetching account by ID: {}", accountId);
        AccountResponse response = accountService.getAccountById(accountId);
        
        ApiResponse<AccountResponse> apiResponse = ApiResponse.success("Account retrieved successfully", response)
                .addLink(Link.self(BASE_URL + "/accounts/" + accountId))
                .addLink("update", BASE_URL + "/accounts/" + accountId, "PUT")
                .addLink("wallets", BASE_URL + "/wallets")
                .addLink("create-wallet", BASE_URL + "/wallets", "POST")
                .addLink("transactions", BASE_URL + "/transactions/account/" + accountId);
        
        // Add links to individual wallets
        if (response.getWallets() != null) {
            for (WalletResponse wallet : response.getWallets()) {
                apiResponse.addLink("wallet:" + wallet.getCurrency(), BASE_URL + "/wallets/" + wallet.getId());
            }
        }
        
        return ResponseEntity.ok(apiResponse);
    }

    @PutMapping("/{accountId}")
    @Operation(summary = "Update account", 
               description = "Updates account details")
    public ResponseEntity<ApiResponse<AccountResponse>> updateAccount(
            @Parameter(description = "Account ID") @PathVariable UUID accountId,
            @Valid @RequestBody AccountUpdateRequest request) {
        log.info("Updating account: {}", accountId);
        AccountResponse response = accountService.updateAccount(accountId, request);
        
        ApiResponse<AccountResponse> apiResponse = ApiResponse.success("Account updated successfully", response)
                .addLink(Link.self(BASE_URL + "/accounts/" + accountId, "PUT"))
                .addLink("account", BASE_URL + "/accounts/" + accountId)
                .addLink("wallets", BASE_URL + "/wallets");
        
        return ResponseEntity.ok(apiResponse);
    }
}
