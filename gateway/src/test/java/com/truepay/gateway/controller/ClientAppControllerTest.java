package com.truepay.gateway.controller;

import com.truepay.gateway.dto.request.CreateClientAppRequest;
import com.truepay.gateway.dto.response.ApiResponse;
import com.truepay.gateway.dto.response.ClientAppResponse;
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

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClientAppController.class)
class ClientAppControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ClientAppService clientAppService;

    @MockBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    private ModelMapper modelMapper = new ModelMapper();

    @BeforeEach
    void setUp() {
        // Initialize modelMapper if needed
    }

    @Test
    void testGetClientApps() throws Exception {
        String username = "testuser";
        List<ClientApp> apps = Arrays.asList(createClientApp(), createClientApp());
        when(jwtService.extractUsername(anyString())).thenReturn(username);
        when(clientAppService.getClientAppsByUsername(username)).thenReturn(apps);

        mockMvc.perform(get("/api/v1/developer/client-apps")
                .header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(clientAppService).getClientAppsByUsername(username);
    }

    @Test
    void testCreateClientApp() throws Exception {
        String username = "testuser";
        CreateClientAppRequest request = new CreateClientAppRequest();
        request.setName("Test App");
        ClientApp saved = createClientApp();
        saved.setName("Test App");

        when(jwtService.extractUsername(anyString())).thenReturn(username);
        when(clientAppService.createClientApp(any(ClientApp.class))).thenReturn(saved);

        mockMvc.perform(post("/api/v1/developer/client-apps")
                .header("Authorization", "Bearer token")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Test App"));

        verify(clientAppService).createClientApp(any(ClientApp.class));
    }

    private ClientApp createClientApp() {
        ClientApp app = new ClientApp();
        app.setId(UUID.randomUUID());
        app.setName("Test App");
        app.setSecret("secret");
        return app;
    }
}