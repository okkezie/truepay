package com.truepay.gateway.service;

import com.truepay.gateway.entity.ApiLog;
import com.truepay.gateway.repository.ApiLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ApiLogService {

    private final ApiLogRepository apiLogRepository;

    @Async
    public void saveLog(ApiLog apiLog) {
        apiLogRepository.save(apiLog);
    }

    public Page<ApiLog> getLogsByUsername(String username, Pageable pageable) {
        return apiLogRepository.findByUsername(username, pageable);
    }

    public Page<ApiLog> getLogsByUsernameAndDateRange(String username, LocalDateTime start, LocalDateTime end, Pageable pageable) {
        return apiLogRepository.findByUsernameAndTimestampBetween(username, start, end, pageable);
    }
}