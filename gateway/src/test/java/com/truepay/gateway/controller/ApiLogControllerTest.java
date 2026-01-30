package com.truepay.gateway.controller;

import com.truepay.gateway.dto.request.ApiLogFilterRequest;
import com.truepay.gateway.entity.ApiLog;
import com.truepay.gateway.security.JwtService;
import com.truepay.gateway.service.ApiLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ApiLogController.class)
class ApiLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ApiLogService apiLogService;

    @MockBean
    private JwtService jwtService;

    private ModelMapper modelMapper = new ModelMapper();

    @BeforeEach
    void setUp() {
        // Initialize if needed
    }

    @Test
    void testGetLogs() throws Exception {
        String username = "testuser";
        Pageable pageable = PageRequest.of(0, 20);
        List<ApiLog> logs = Arrays.asList(createApiLog());
        Page<ApiLog> page = new PageImpl<>(logs, pageable, 1);

        when(jwtService.extractUsername(anyString())).thenReturn(username);
        when(apiLogService.getLogsByUsername(username, pageable)).thenReturn(page);

        mockMvc.perform(get("/api/v1/developer/logs")
                .header("Authorization", "Bearer token")
                .param("page", "0")
                .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(apiLogService).getLogsByUsername(username, pageable);
    }

    private ApiLog createApiLog() {
        ApiLog log = new ApiLog();
        log.setId(UUID.randomUUID());
        log.setRequestMethod("GET");
        log.setRequestUri("/api/test");
        log.setResponseStatus(200);
        log.setTimestamp(LocalDateTime.now());
        return log;
    }
}