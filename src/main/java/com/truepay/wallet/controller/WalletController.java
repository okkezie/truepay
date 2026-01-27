package com.truepay.wallet.controller;

import com.truepay.wallet.dto.request.CreateWalletRequest;
import com.truepay.wallet.dto.response.ApiResponse;
import com.truepay.wallet.dto.response.BalanceResponse;
import com.truepay.wallet.dto.response.Link;
import com.truepay.wallet.dto.response.WalletResponse;
import com.truepay.wallet.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Wallet Management", description = "Wallet management APIs")
public class WalletController {

    private static final String BASE_URL = "/api/v1";
    
    private final WalletService walletService;

    @PostMapping
    @Operation(summary = "Create a new wallet", 
               description = "Creates a new wallet for the current user's account with the specified currency")
    public ResponseEntity<ApiResponse<WalletResponse>> createWallet(
            @Valid @RequestBody CreateWalletRequest request) {
        log.info("Creating new wallet with currency: {}", request.getCurrency());
        WalletResponse response = walletService.createWallet(request);
        
        ApiResponse<WalletResponse> apiResponse = ApiResponse.success("Wallet created successfully", response)
                .addLink(Link.self(BASE_URL + "/wallets", "POST"))
                .addLink("wallet", BASE_URL + "/wallets/" + response.getId())
                .addLink("balance", BASE_URL + "/wallets/" + response.getId() + "/balance")
                .addLink("transactions", BASE_URL + "/transactions/wallet/" + response.getId())
                .addLink("transfer", BASE_URL + "/transactions/transfer", "POST")
                .addLink("account", BASE_URL + "/accounts/" + response.getAccountId());
        
        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    @GetMapping("/{walletId}")
    @Operation(summary = "Get wallet by ID", 
               description = "Retrieves wallet details by wallet ID")
    public ResponseEntity<ApiResponse<WalletResponse>> getWalletById(
            @Parameter(description = "Wallet ID") @PathVariable UUID walletId) {
        log.info("Fetching wallet by ID: {}", walletId);
        WalletResponse response = walletService.getWalletById(walletId);
        
        ApiResponse<WalletResponse> apiResponse = ApiResponse.success("Wallet retrieved successfully", response)
                .addLink(Link.self(BASE_URL + "/wallets/" + walletId))
                .addLink("balance", BASE_URL + "/wallets/" + walletId + "/balance")
                .addLink("transactions", BASE_URL + "/transactions/wallet/" + walletId)
                .addLink("transfer", BASE_URL + "/transactions/transfer", "POST")
                .addLink("account", BASE_URL + "/accounts/" + response.getAccountId())
                .addLink("all-wallets", BASE_URL + "/wallets");
        
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/{walletId}/balance")
    @Operation(summary = "Get wallet balance", 
               description = "Retrieves the current balance of a wallet")
    public ResponseEntity<ApiResponse<BalanceResponse>> getWalletBalance(
            @Parameter(description = "Wallet ID") @PathVariable UUID walletId) {
        log.info("Fetching wallet balance for ID: {}", walletId);
        BalanceResponse response = walletService.getWalletBalance(walletId);
        
        ApiResponse<BalanceResponse> apiResponse = ApiResponse.success("Balance retrieved successfully", response)
                .addLink(Link.self(BASE_URL + "/wallets/" + walletId + "/balance"))
                .addLink("wallet", BASE_URL + "/wallets/" + walletId)
                .addLink("transactions", BASE_URL + "/transactions/wallet/" + walletId)
                .addLink("transfer", BASE_URL + "/transactions/transfer", "POST");
        
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping
    @Operation(summary = "Get all wallets", 
               description = "Retrieves all wallets for the current user")
    public ResponseEntity<ApiResponse<List<WalletResponse>>> getCurrentUserWallets() {
        log.info("Fetching wallets for current user");
        List<WalletResponse> wallets = walletService.getCurrentUserWallets();
        
        ApiResponse<List<WalletResponse>> apiResponse = ApiResponse.success("Wallets retrieved successfully", wallets)
                .addLink(Link.self(BASE_URL + "/wallets"))
                .addLink("create-wallet", BASE_URL + "/wallets", "POST")
                .addLink("account", BASE_URL + "/accounts/me");
        
        // Add links to individual wallets
        for (WalletResponse wallet : wallets) {
            apiResponse.addLink("wallet:" + wallet.getCurrency(), BASE_URL + "/wallets/" + wallet.getId());
        }
        
        return ResponseEntity.ok(apiResponse);
    }
}
