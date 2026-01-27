package com.truepay.wallet.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.truepay.wallet.dto.request.AccountUpdateRequest;
import com.truepay.wallet.dto.response.AccountResponse;
import com.truepay.wallet.dto.response.WalletResponse;
import com.truepay.wallet.enums.AccountStatus;
import com.truepay.wallet.enums.Currency;
import com.truepay.wallet.enums.WalletStatus;
import com.truepay.wallet.exception.ResourceNotFoundException;
import com.truepay.wallet.security.JwtService;
import com.truepay.wallet.service.AccountService;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = WalletServiceApplication.class, webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class AccountControllerTest {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    private ObjectMapper objectMapper;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private JwtService jwtService;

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
    void getCurrentUserAccount_shouldReturn200() throws Exception {
        // Given
        AccountResponse response = createAccountResponse();
        when(accountService.getCurrentUserAccount()).thenReturn(response);

        // When/Then
        mockMvc.perform(get("/api/v1/accounts/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accountNumber").value("TRP1234567890"));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void getAccountById_shouldReturn200_whenAccountExists() throws Exception {
        // Given
        AccountResponse response = createAccountResponse();
        when(accountService.getAccountById(accountId)).thenReturn(response);

        // When/Then
        mockMvc.perform(get("/api/v1/accounts/{accountId}", accountId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(accountId.toString()));
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void getAccountById_shouldReturn404_whenAccountNotFound() throws Exception {
        // Given
        when(accountService.getAccountById(accountId))
                .thenThrow(new ResourceNotFoundException("Account", "id", accountId));

        // When/Then
        mockMvc.perform(get("/api/v1/accounts/{accountId}", accountId))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "test@example.com")
    void updateAccount_shouldReturn200_whenValidRequest() throws Exception {
        // Given
        AccountUpdateRequest request = AccountUpdateRequest.builder()
                .firstName("UpdatedFirstName")
                .lastName("UpdatedLastName")
                .phoneNumber("+1987654321")
                .address("456 New St")
                .build();

        AccountResponse response = createAccountResponse();
        response.setFirstName("UpdatedFirstName");
        response.setLastName("UpdatedLastName");
        
        when(accountService.updateAccount(eq(accountId), any(AccountUpdateRequest.class)))
                .thenReturn(response);

        // When/Then
        mockMvc.perform(put("/api/v1/accounts/{accountId}", accountId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void getAccount_shouldReturn403_whenNotAuthenticated() throws Exception {
        // When/Then
        mockMvc.perform(get("/api/v1/accounts/me"))
                .andExpect(status().isForbidden());
    }

    private AccountResponse createAccountResponse() {
        WalletResponse wallet = WalletResponse.builder()
                .id(UUID.randomUUID())
                .walletAddress("USD-ABC123")
                .name("USD Wallet")
                .currency(Currency.USD)
                .balance(new BigDecimal("1000.00"))
                .status(WalletStatus.ACTIVE)
                .accountId(accountId)
                .createdAt(LocalDateTime.now())
                .build();

        return AccountResponse.builder()
                .id(accountId)
                .accountNumber("TRP1234567890")
                .firstName("John")
                .lastName("Doe")
                .email("test@example.com")
                .phoneNumber("+1234567890")
                .address("123 Main St")
                .status(AccountStatus.ACTIVE)
                .createdAt(LocalDateTime.now())
                .wallets(Arrays.asList(wallet))
                .build();
    }
}
