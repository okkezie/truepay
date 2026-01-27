package com.truepay.wallet.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.truepay.wallet.dto.request.TransferRequest;
import com.truepay.wallet.dto.response.TransactionResponse;
import com.truepay.wallet.enums.Currency;
import com.truepay.wallet.enums.TransactionStatus;
import com.truepay.wallet.enums.TransactionType;
import com.truepay.wallet.exception.CurrencyMismatchException;
import com.truepay.wallet.exception.InsufficientFundsException;
import com.truepay.wallet.security.JwtService;
import com.truepay.wallet.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;

import com.truepay.wallet.WalletServiceApplication;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = WalletServiceApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class TransactionControllerTest {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    private ObjectMapper objectMapper;

    @MockitoBean
    private TransactionService transactionService;

    @MockitoBean
    private JwtService jwtService;

    private final UUID sourceWalletId = UUID.randomUUID();
    private final UUID destinationWalletId = UUID.randomUUID();
    private final UUID transactionId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new com.fasterxml.jackson.datatype.jsr310.JavaTimeModule());
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void transfer_shouldReturn201_whenValidRequest() throws Exception {
        // Given
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(new BigDecimal("100.00"))
                .description("Test transfer")
                .build();

        TransactionResponse response = TransactionResponse.builder()
                .id(transactionId)
                .reference("TXN123")
                .type(TransactionType.TRANSFER)
                .amount(new BigDecimal("100.00"))
                .currency(Currency.USD)
                .status(TransactionStatus.COMPLETED)
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .createdAt(LocalDateTime.now())
                .build();

        when(transactionService.transfer(any(TransferRequest.class))).thenReturn(response);

        // When/Then
        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void transfer_shouldReturn400_whenAmountZero() throws Exception {
        // Given
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(BigDecimal.ZERO)
                .build();

        // When/Then
        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void transfer_shouldReturn400_whenInsufficientFunds() throws Exception {
        // Given
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(new BigDecimal("10000.00"))
                .build();

        when(transactionService.transfer(any(TransferRequest.class)))
                .thenThrow(new InsufficientFundsException(new BigDecimal("10000.00"), new BigDecimal("1000.00")));

        // When/Then
        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Insufficient Funds"));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void transfer_shouldReturn400_whenCurrencyMismatch() throws Exception {
        // Given
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(new BigDecimal("100.00"))
                .build();

        when(transactionService.transfer(any(TransferRequest.class)))
                .thenThrow(new CurrencyMismatchException(Currency.USD, Currency.EUR));

        // When/Then
        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Currency Mismatch"));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void getTransactionById_shouldReturn200_whenTransactionExists() throws Exception {
        // Given
        TransactionResponse response = TransactionResponse.builder()
                .id(transactionId)
                .reference("TXN123")
                .type(TransactionType.TRANSFER)
                .amount(new BigDecimal("100.00"))
                .currency(Currency.USD)
                .status(TransactionStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .build();

        when(transactionService.getTransactionById(transactionId)).thenReturn(response);

        // When/Then
        mockMvc.perform(get("/api/v1/transactions/{transactionId}", transactionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(transactionId.toString()));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void getTransactionByReference_shouldReturn200_whenTransactionExists() throws Exception {
        // Given
        TransactionResponse response = TransactionResponse.builder()
                .id(transactionId)
                .reference("TXN123")
                .type(TransactionType.TRANSFER)
                .amount(new BigDecimal("100.00"))
                .currency(Currency.USD)
                .status(TransactionStatus.COMPLETED)
                .createdAt(LocalDateTime.now())
                .build();

        when(transactionService.getTransactionByReference("TXN123")).thenReturn(response);

        // When/Then
        mockMvc.perform(get("/api/v1/transactions/reference/{reference}", "TXN123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.reference").value("TXN123"));
    }

    @Test
    void transfer_shouldReturn403_whenNotAuthenticated() throws Exception {
        // Given
        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceWalletId)
                .destinationWalletId(destinationWalletId)
                .amount(new BigDecimal("100.00"))
                .build();

        // When/Then
        mockMvc.perform(post("/api/v1/transactions/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }
}
