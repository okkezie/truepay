package com.truepay.wallet.controller;

import com.truepay.wallet.dto.request.TransactionFilterRequest;
import com.truepay.wallet.dto.request.TransferRequest;
import com.truepay.wallet.dto.response.ApiResponse;
import com.truepay.wallet.dto.response.Link;
import com.truepay.wallet.dto.response.PagedResponse;
import com.truepay.wallet.dto.response.TransactionResponse;
import com.truepay.wallet.enums.TransactionStatus;
import com.truepay.wallet.enums.TransactionType;
import com.truepay.wallet.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Transaction Management", description = "Transaction and fund transfer APIs")
public class TransactionController {

    private static final String BASE_URL = "/api/v1";
    
    private final TransactionService transactionService;

    @PostMapping("/transfer")
    @Operation(summary = "Transfer funds between wallets", 
               description = "Transfers funds from one wallet to another. Both wallets must have the same currency.")
    public ResponseEntity<ApiResponse<TransactionResponse>> transfer(
            @Valid @RequestBody TransferRequest request) {
        log.info("Transfer request received. Source: {}, Destination: {}, Amount: {}", 
                request.getSourceWalletId(), request.getDestinationWalletId(), request.getAmount());
        TransactionResponse response = transactionService.transfer(request);
        
        ApiResponse<TransactionResponse> apiResponse = ApiResponse.success("Transfer completed successfully", response)
                .addLink(Link.self(BASE_URL + "/transactions/transfer", "POST"))
                .addLink("transaction", BASE_URL + "/transactions/" + response.getId())
                .addLink("source-wallet", BASE_URL + "/wallets/" + response.getSourceWalletId())
                .addLink("destination-wallet", BASE_URL + "/wallets/" + response.getDestinationWalletId())
                .addLink("source-wallet-balance", BASE_URL + "/wallets/" + response.getSourceWalletId() + "/balance")
                .addLink("destination-wallet-balance", BASE_URL + "/wallets/" + response.getDestinationWalletId() + "/balance");
        
        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    @GetMapping("/{transactionId}")
    @Operation(summary = "Get transaction by ID", 
               description = "Retrieves transaction details by transaction ID")
    public ResponseEntity<ApiResponse<TransactionResponse>> getTransactionById(
            @Parameter(description = "Transaction ID") @PathVariable UUID transactionId) {
        log.info("Fetching transaction by ID: {}", transactionId);
        TransactionResponse response = transactionService.getTransactionById(transactionId);
        
        ApiResponse<TransactionResponse> apiResponse = ApiResponse.success("Transaction retrieved successfully", response)
                .addLink(Link.self(BASE_URL + "/transactions/" + transactionId));
        
        addTransactionLinks(apiResponse, response);
        
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/reference/{reference}")
    @Operation(summary = "Get transaction by reference", 
               description = "Retrieves transaction details by reference number")
    public ResponseEntity<ApiResponse<TransactionResponse>> getTransactionByReference(
            @Parameter(description = "Transaction reference") @PathVariable String reference) {
        log.info("Fetching transaction by reference: {}", reference);
        TransactionResponse response = transactionService.getTransactionByReference(reference);
        
        ApiResponse<TransactionResponse> apiResponse = ApiResponse.success("Transaction retrieved successfully", response)
                .addLink(Link.self(BASE_URL + "/transactions/reference/" + reference))
                .addLink("transaction", BASE_URL + "/transactions/" + response.getId());
        
        addTransactionLinks(apiResponse, response);
        
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/wallet/{walletId}")
    @Operation(summary = "Get transactions by wallet ID", 
               description = "Retrieves paginated transaction history for a specific wallet with optional filters")
    public ResponseEntity<PagedResponse<TransactionResponse>> getTransactionsByWalletId(
            @Parameter(description = "Wallet ID") @PathVariable UUID walletId,
            @Parameter(description = "Transaction type filter") @RequestParam(required = false) TransactionType type,
            @Parameter(description = "Transaction status filter") @RequestParam(required = false) TransactionStatus status,
            @Parameter(description = "Start date filter (ISO format)") @RequestParam(required = false) LocalDateTime startDate,
            @Parameter(description = "End date filter (ISO format)") @RequestParam(required = false) LocalDateTime endDate,
            @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction (asc/desc)") @RequestParam(defaultValue = "desc") String sortDir) {
        
        log.info("Fetching transactions for wallet: {} with filters", walletId);
        
        TransactionFilterRequest filter = TransactionFilterRequest.builder()
                .type(type)
                .status(status)
                .startDate(startDate)
                .endDate(endDate)
                .build();
        
        Sort sort = sortDir.equalsIgnoreCase("asc") 
                ? Sort.by(sortBy).ascending() 
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<TransactionResponse> transactions = transactionService.getTransactionsByWalletId(walletId, filter, pageable);
        
        String baseUrl = BASE_URL + "/transactions/wallet/" + walletId;
        PagedResponse<TransactionResponse> response = PagedResponse.of("Transactions retrieved successfully", transactions, baseUrl)
                .addLink("wallet", BASE_URL + "/wallets/" + walletId)
                .addLink("wallet-balance", BASE_URL + "/wallets/" + walletId + "/balance")
                .addLink("transfer", BASE_URL + "/transactions/transfer", "POST");
        
        return ResponseEntity.ok(response);
    }

    @GetMapping("/account/{accountId}")
    @Operation(summary = "Get transactions by account ID", 
               description = "Retrieves paginated transaction history for all wallets under an account with optional filters")
    public ResponseEntity<PagedResponse<TransactionResponse>> getTransactionsByAccountId(
            @Parameter(description = "Account ID") @PathVariable UUID accountId,
            @Parameter(description = "Transaction type filter") @RequestParam(required = false) TransactionType type,
            @Parameter(description = "Transaction status filter") @RequestParam(required = false) TransactionStatus status,
            @Parameter(description = "Start date filter (ISO format)") @RequestParam(required = false) LocalDateTime startDate,
            @Parameter(description = "End date filter (ISO format)") @RequestParam(required = false) LocalDateTime endDate,
            @Parameter(description = "Page number (0-based)") @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Page size") @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "Sort field") @RequestParam(defaultValue = "createdAt") String sortBy,
            @Parameter(description = "Sort direction (asc/desc)") @RequestParam(defaultValue = "desc") String sortDir) {
        
        log.info("Fetching transactions for account: {} with filters", accountId);
        
        TransactionFilterRequest filter = TransactionFilterRequest.builder()
                .type(type)
                .status(status)
                .startDate(startDate)
                .endDate(endDate)
                .build();
        
        Sort sort = sortDir.equalsIgnoreCase("asc") 
                ? Sort.by(sortBy).ascending() 
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<TransactionResponse> transactions = transactionService.getTransactionsByAccountId(accountId, filter, pageable);
        
        String baseUrl = BASE_URL + "/transactions/account/" + accountId;
        PagedResponse<TransactionResponse> response = PagedResponse.of("Transactions retrieved successfully", transactions, baseUrl)
                .addLink("account", BASE_URL + "/accounts/" + accountId)
                .addLink("wallets", BASE_URL + "/wallets")
                .addLink("transfer", BASE_URL + "/transactions/transfer", "POST");
        
        return ResponseEntity.ok(response);
    }
    
    private void addTransactionLinks(ApiResponse<TransactionResponse> apiResponse, TransactionResponse transaction) {
        if (transaction.getSourceWalletId() != null) {
            apiResponse.addLink("source-wallet", BASE_URL + "/wallets/" + transaction.getSourceWalletId());
            apiResponse.addLink("source-wallet-transactions", BASE_URL + "/transactions/wallet/" + transaction.getSourceWalletId());
        }
        if (transaction.getDestinationWalletId() != null) {
            apiResponse.addLink("destination-wallet", BASE_URL + "/wallets/" + transaction.getDestinationWalletId());
            apiResponse.addLink("destination-wallet-transactions", BASE_URL + "/transactions/wallet/" + transaction.getDestinationWalletId());
        }
        apiResponse.addLink("transfer", BASE_URL + "/transactions/transfer", "POST");
    }
}
