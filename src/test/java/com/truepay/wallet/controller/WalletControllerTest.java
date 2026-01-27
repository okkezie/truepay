package com.truepay.wallet.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.truepay.wallet.dto.request.CreateWalletRequest;
import com.truepay.wallet.dto.response.BalanceResponse;
import com.truepay.wallet.dto.response.WalletResponse;
import com.truepay.wallet.enums.Currency;
import com.truepay.wallet.enums.WalletStatus;
import com.truepay.wallet.exception.ResourceNotFoundException;
import com.truepay.wallet.security.JwtService;
import com.truepay.wallet.service.WalletService;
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
import java.util.Arrays;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = WalletServiceApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class WalletControllerTest {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    private ObjectMapper objectMapper;

    @MockitoBean
    private WalletService walletService;

    @MockitoBean
    private JwtService jwtService;

    private final UUID walletId = UUID.randomUUID();
    private final UUID accountId = UUID.randomUUID();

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
    void createWallet_shouldReturn201_whenValidRequest() throws Exception {
        // Given
        CreateWalletRequest request = CreateWalletRequest.builder()
                .currency(Currency.EUR)
                .name("EUR Wallet")
                .build();

        WalletResponse response = WalletResponse.builder()
                .id(walletId)
                .walletAddress("EUR-ABC123")
                .name("EUR Wallet")
                .currency(Currency.EUR)
                .balance(BigDecimal.ZERO)
                .status(WalletStatus.ACTIVE)
                .accountId(accountId)
                .build();

        when(walletService.createWallet(any(CreateWalletRequest.class))).thenReturn(response);

        // When/Then
        mockMvc.perform(post("/api/v1/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.currency").value("EUR"));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void createWallet_shouldReturn400_whenCurrencyMissing() throws Exception {
        // Given
        CreateWalletRequest request = CreateWalletRequest.builder()
                .name("EUR Wallet")
                .build();

        // When/Then
        mockMvc.perform(post("/api/v1/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void getWalletById_shouldReturn200_whenWalletExists() throws Exception {
        // Given
        WalletResponse response = WalletResponse.builder()
                .id(walletId)
                .walletAddress("USD-ABC123")
                .name("USD Wallet")
                .currency(Currency.USD)
                .balance(new BigDecimal("1000.00"))
                .status(WalletStatus.ACTIVE)
                .accountId(accountId)
                .build();

        when(walletService.getWalletById(walletId)).thenReturn(response);

        // When/Then
        mockMvc.perform(get("/api/v1/wallets/{walletId}", walletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(walletId.toString()));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void getWalletById_shouldReturn404_whenWalletNotFound() throws Exception {
        // Given
        when(walletService.getWalletById(walletId))
                .thenThrow(new ResourceNotFoundException("Wallet", "id", walletId));

        // When/Then
        mockMvc.perform(get("/api/v1/wallets/{walletId}", walletId))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void getWalletBalance_shouldReturn200_whenWalletExists() throws Exception {
        // Given
        BalanceResponse response = BalanceResponse.builder()
                .walletId(walletId)
                .walletAddress("USD-ABC123")
                .currency(Currency.USD)
                .balance(new BigDecimal("1000.00"))
                .asOf(LocalDateTime.now())
                .build();

        when(walletService.getWalletBalance(walletId)).thenReturn(response);

        // When/Then
        mockMvc.perform(get("/api/v1/wallets/{walletId}/balance", walletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.balance").value(1000.00));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void getCurrentUserWallets_shouldReturn200() throws Exception {
        // Given
        WalletResponse wallet1 = WalletResponse.builder()
                .id(UUID.randomUUID())
                .currency(Currency.USD)
                .balance(new BigDecimal("1000.00"))
                .accountId(accountId)
                .build();

        WalletResponse wallet2 = WalletResponse.builder()
                .id(UUID.randomUUID())
                .currency(Currency.EUR)
                .balance(new BigDecimal("500.00"))
                .accountId(accountId)
                .build();

        when(walletService.getCurrentUserWallets()).thenReturn(Arrays.asList(wallet1, wallet2));

        // When/Then
        mockMvc.perform(get("/api/v1/wallets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getWallets_shouldReturn403_whenNotAuthenticated() throws Exception {
        // When/Then
        mockMvc.perform(get("/api/v1/wallets"))
                .andExpect(status().isForbidden());
    }
}
