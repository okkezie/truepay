package com.truepay.gateway.service;

import com.truepay.gateway.entity.ApiLog;
import com.truepay.gateway.repository.ApiLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ApiLogServiceTest {

    @Mock
    private ApiLogRepository apiLogRepository;

    @InjectMocks
    private ApiLogService apiLogService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testSaveLog() {
        ApiLog log = new ApiLog();
        doNothing().when(apiLogRepository).save(log);

        apiLogService.saveLog(log);

        verify(apiLogRepository).save(log);
    }

    @Test
    void testGetLogsByUsername() {
        String username = "testuser";
        Pageable pageable = PageRequest.of(0, 10);
        List<ApiLog> logs = Arrays.asList(new ApiLog(), new ApiLog());
        Page<ApiLog> page = new PageImpl<>(logs, pageable, 2);
        when(apiLogRepository.findByUsername(username, pageable)).thenReturn(page);

        Page<ApiLog> result = apiLogService.getLogsByUsername(username, pageable);

        assertEquals(2, result.getContent().size());
        verify(apiLogRepository).findByUsername(username, pageable);
    }

    @Test
    void testGetLogsByUsernameAndDateRange() {
        String username = "testuser";
        LocalDateTime start = LocalDateTime.now().minusDays(1);
        LocalDateTime end = LocalDateTime.now();
        Pageable pageable = PageRequest.of(0, 10);
        List<ApiLog> logs = Arrays.asList(new ApiLog());
        Page<ApiLog> page = new PageImpl<>(logs, pageable, 1);
        when(apiLogRepository.findByUsernameAndTimestampBetween(eq(username), eq(start), eq(end), eq(pageable))).thenReturn(page);

        Page<ApiLog> result = apiLogService.getLogsByUsernameAndDateRange(username, start, end, pageable);

        assertEquals(1, result.getContent().size());
        verify(apiLogRepository).findByUsernameAndTimestampBetween(username, start, end, pageable);
    }
}