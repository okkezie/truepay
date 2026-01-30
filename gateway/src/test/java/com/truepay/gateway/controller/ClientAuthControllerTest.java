package com.truepay.gateway.controller;

import com.truepay.gateway.dto.request.ClientAuthRequest;
import com.truepay.gateway.dto.response.ClientAuthResponse;
import com.truepay.gateway.entity.ClientApp;
import com.truepay.gateway.security.JwtService;
import com.truepay.gateway.service.ClientAppService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClientAuthController.class)
class ClientAuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClientAppService clientAppService;

    @MockBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        // Initialize if needed
    }

    @Test
    void testAuthenticateClient() throws Exception {
        ClientAuthRequest request = new ClientAuthRequest();
        request.setClientSecret("secret");
        ClientApp app = new ClientApp();
        app.setUsername("testuser");

        when(clientAppService.getClientAppBySecret("secret")).thenReturn(Optional.of(app));
        when(jwtService.generateToken("testuser")).thenReturn("jwt-token");

        mockMvc.perform(post("/api/v1/developer/auth/client")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").value("jwt-token"));

        verify(clientAppService).getClientAppBySecret("secret");
        verify(jwtService).generateToken("testuser");
    }

    @Test
    void testAuthenticateClientInvalidSecret() throws Exception {
        ClientAuthRequest request = new ClientAuthRequest();
        request.setClientSecret("invalid");

        when(clientAppService.getClientAppBySecret("invalid")).thenReturn(Optional.empty());

        mockMvc.perform(post("/api/v1/developer/auth/client")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError()); // Since we throw RuntimeException

        verify(clientAppService).getClientAppBySecret("invalid");
    }
}