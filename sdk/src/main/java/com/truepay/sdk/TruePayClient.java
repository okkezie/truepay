package com.truepay.sdk;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.truepay.sdk.dto.*;
import com.truepay.sdk.dto.request.*;
import com.truepay.sdk.enums.TransactionStatus;
import com.truepay.sdk.enums.TransactionType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
public class TruePayClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String baseUrl;
    private String authToken;

    public TruePayClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    private HttpHeaders createHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (authToken != null) {
            headers.setBearerAuth(authToken);
        }
        return headers;
    }

    @SuppressWarnings("unchecked")
    private <T> ApiResponse<T> handleResponse(ResponseEntity<String> response, Class<T> dataType) {
        try {
            // Parse the JSON response
            Map<String, Object> responseMap = objectMapper.readValue(response.getBody(),
                new TypeReference<Map<String, Object>>() {});

            // Check if this is an ErrorResponse (has "status" field) or ApiResponse (has "success" field)
            if (responseMap.containsKey("status")) {
                // This is an ErrorResponse
                Integer status = (Integer) responseMap.get("status");
                String error = (String) responseMap.get("error");
                String message = (String) responseMap.get("message");
                LocalDateTime timestamp = responseMap.get("timestamp") != null ?
                    LocalDateTime.parse((String) responseMap.get("timestamp")) : null;

                ApiResponse<T> apiResponse = new ApiResponse<>();
                apiResponse.setSuccess(false);
                apiResponse.setMessage(message != null ? message : error);
                apiResponse.setTimestamp(timestamp);
                return apiResponse;
            } else {
                // This is an ApiResponse
                Boolean success = (Boolean) responseMap.get("success");
                String message = (String) responseMap.get("message");
                LocalDateTime timestamp = responseMap.get("timestamp") != null ?
                    LocalDateTime.parse((String) responseMap.get("timestamp")) : null;
                List<Map<String, Object>> linksData = (List<Map<String, Object>>) responseMap.get("links");

                List<Link> links = new ArrayList<>();
                if (linksData != null) {
                    for (Map<String, Object> linkData : linksData) {
                        String rel = (String) linkData.get("rel");
                        String href = (String) linkData.get("href");
                        String method = (String) linkData.get("method");
                        links.add(new Link(rel, href, method));
                    }
                }

                T data = null;
                if (responseMap.get("data") != null) {
                    String dataJson = objectMapper.writeValueAsString(responseMap.get("data"));
                    data = objectMapper.readValue(dataJson, dataType);
                }

                ApiResponse<T> apiResponse = new ApiResponse<>();
                apiResponse.setSuccess(success != null ? success : false);
                apiResponse.setMessage(message);
                apiResponse.setData(data);
                apiResponse.setTimestamp(timestamp);
                apiResponse.setLinks(links);

                return apiResponse;
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to parse API response: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> ApiResponse<T> handleResponse(ResponseEntity<String> response, TypeReference<T> dataTypeRef) {
        try {
            // Parse the JSON response manually to handle generics properly
            Map<String, Object> responseMap = objectMapper.readValue(response.getBody(),
                new TypeReference<Map<String, Object>>() {});

            Boolean success = (Boolean) responseMap.get("success");
            String message = (String) responseMap.get("message");
            LocalDateTime timestamp = responseMap.get("timestamp") != null ?
                LocalDateTime.parse((String) responseMap.get("timestamp")) : null;
            List<Map<String, Object>> linksData = (List<Map<String, Object>>) responseMap.get("links");

            List<Link> links = new ArrayList<>();
            if (linksData != null) {
                for (Map<String, Object> linkData : linksData) {
                    String rel = (String) linkData.get("rel");
                    String href = (String) linkData.get("href");
                    String method = (String) linkData.get("method");
                    links.add(new Link(rel, href, method));
                }
            }

            T data = null;
            if (responseMap.get("data") != null) {
                String dataJson = objectMapper.writeValueAsString(responseMap.get("data"));
                data = objectMapper.readValue(dataJson, dataTypeRef);
            }

            ApiResponse<T> apiResponse = new ApiResponse<>();
            apiResponse.setSuccess(success != null ? success : false);
            apiResponse.setMessage(message);
            apiResponse.setData(data);
            apiResponse.setTimestamp(timestamp);
            apiResponse.setLinks(links);

            if (apiResponse.isSuccess()) {
                return apiResponse;
            }
            throw new RuntimeException("API call failed: " + apiResponse.getMessage());

        } catch (Exception e) {
            throw new RuntimeException("Failed to parse API response: " + e.getMessage(), e);
        }
    }

    // Auth methods
    public ApiResponse<RegistrationResponse> register(RegisterRequest request) {
        String url = baseUrl + "/api/v1/auth/register";
        HttpEntity<RegisterRequest> entity = new HttpEntity<>(request, createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
        return handleResponse(response, RegistrationResponse.class);
    }

    public ApiResponse<AuthResponse> login(LoginRequest request) {
        String url = baseUrl + "/api/v1/auth/login";
        HttpEntity<LoginRequest> entity = new HttpEntity<>(request, createHeaders());
        try {
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
            ApiResponse<AuthResponse> authResponse = handleResponse(response, AuthResponse.class);
            if (authResponse.isSuccess() && authResponse.getData() != null) {
                this.authToken = authResponse.getData().getAccessToken();
            }
            return authResponse;
        } catch (HttpClientErrorException e) {
            // Handle HTTP error responses (like 401)
            // Create error response based on status code
            ApiResponse<AuthResponse> errorResponse = new ApiResponse<>();
            errorResponse.setSuccess(false);

            if (e.getStatusCode().value() == 401) {
                errorResponse.setMessage("Email not verified. Please verify your email before logging in.");
            } else {
                errorResponse.setMessage("Login failed: " + e.getStatusText());
            }

            return errorResponse;
        }
    }

    public ApiResponse<Void> verifyEmail(String token) {
        String url = baseUrl + "/api/v1/auth/verify-email?token=" + token;
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return handleResponse(response, Void.class);
    }

    public ApiResponse<Void> resendVerificationEmail(String email) {
        String url = baseUrl + "/api/v1/auth/resend-verification?email=" + email;
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
        return handleResponse(response, Void.class);
    }

    public ApiResponse<Void> resendVerificationEmailForCurrentUser() {
        String url = baseUrl + "/api/v1/auth/resend-verification/me";
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
        return handleResponse(response, Void.class);
    }

    // Account methods
    public ApiResponse<AccountResponse> getCurrentUserAccount() {
        String url = baseUrl + "/api/v1/accounts/me";
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return handleResponse(response, AccountResponse.class);
    }

    public ApiResponse<AccountResponse> getAccountById(UUID accountId) {
        String url = baseUrl + "/api/v1/accounts/" + accountId;
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return handleResponse(response, AccountResponse.class);
    }

    public ApiResponse<AccountResponse> updateAccount(UUID accountId, AccountUpdateRequest request) {
        String url = baseUrl + "/api/v1/accounts/" + accountId;
        HttpEntity<AccountUpdateRequest> entity = new HttpEntity<>(request, createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.PUT, entity, String.class);
        return handleResponse(response, AccountResponse.class);
    }

    // Wallet methods
    public ApiResponse<WalletResponse> createWallet(CreateWalletRequest request) {
        String url = baseUrl + "/api/v1/wallets";
        HttpEntity<CreateWalletRequest> entity = new HttpEntity<>(request, createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
        return handleResponse(response, WalletResponse.class);
    }

    public ApiResponse<WalletResponse> getWalletById(UUID walletId) {
        String url = baseUrl + "/api/v1/wallets/" + walletId;
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return handleResponse(response, WalletResponse.class);
    }

    public ApiResponse<BalanceResponse> getWalletBalance(UUID walletId) {
        String url = baseUrl + "/api/v1/wallets/" + walletId + "/balance";
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return handleResponse(response, BalanceResponse.class);
    }

    public ApiResponse<List<WalletResponse>> getCurrentUserWallets() {
        String url = baseUrl + "/api/v1/wallets";
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return handleResponse(response, new TypeReference<List<WalletResponse>>() {});
    }

    // Transaction methods
    public ApiResponse<TransactionResponse> transfer(TransferRequest request) {
        String url = baseUrl + "/api/v1/transactions/transfer";
        HttpEntity<TransferRequest> entity = new HttpEntity<>(request, createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.POST, entity, String.class);
        return handleResponse(response, TransactionResponse.class);
    }

    public ApiResponse<TransactionResponse> getTransactionById(UUID transactionId) {
        String url = baseUrl + "/api/v1/transactions/" + transactionId;
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return handleResponse(response, TransactionResponse.class);
    }

    public ApiResponse<TransactionResponse> getTransactionByReference(String reference) {
        String url = baseUrl + "/api/v1/transactions/reference/" + reference;
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return handleResponse(response, TransactionResponse.class);
    }

    public PagedResponse<TransactionResponse> getTransactionsByWalletId(UUID walletId, TransactionType type, TransactionStatus status,
                                                                        LocalDateTime startDate, LocalDateTime endDate, int page, int size, String sortBy, String sortDir) {
        String url = baseUrl + "/api/v1/transactions/wallet/" + walletId;
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        // Build query params
        StringBuilder query = new StringBuilder();
        if (type != null) query.append("&type=").append(type);
        if (status != null) query.append("&status=").append(status);
        if (startDate != null) query.append("&startDate=").append(startDate);
        if (endDate != null) query.append("&endDate=").append(endDate);
        query.append("&page=").append(page);
        query.append("&size=").append(size);
        query.append("&sortBy=").append(sortBy);
        query.append("&sortDir=").append(sortDir);
        if (query.length() > 0) url += "?" + query.substring(1);
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return parsePagedResponse(response.getBody());
    }

    public PagedResponse<TransactionResponse> getTransactionsByAccountId(UUID accountId, TransactionType type, TransactionStatus status,
                                                                          LocalDateTime startDate, LocalDateTime endDate, int page, int size, String sortBy, String sortDir) {
        String url = baseUrl + "/api/v1/transactions/account/" + accountId;
        HttpEntity<Void> entity = new HttpEntity<>(createHeaders());
        StringBuilder query = new StringBuilder();
        if (type != null) query.append("&type=").append(type);
        if (status != null) query.append("&status=").append(status);
        if (startDate != null) query.append("&startDate=").append(startDate);
        if (endDate != null) query.append("&endDate=").append(endDate);
        query.append("&page=").append(page);
        query.append("&size=").append(size);
        query.append("&sortBy=").append(sortBy);
        query.append("&sortDir=").append(sortDir);
        if (query.length() > 0) url += "?" + query.substring(1);
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
        return parsePagedResponse(response.getBody());
    }

    private PagedResponse<TransactionResponse> parsePagedResponse(String responseBody) {
        try {
            return objectMapper.readValue(responseBody, new TypeReference<PagedResponse<TransactionResponse>>() {});
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse paged response: " + e.getMessage(), e);
        }
    }

    // Utility methods
    public void setAuthToken(String token) {
        this.authToken = token;
    }

    public void clearAuthToken() {
        this.authToken = null;
    }
}