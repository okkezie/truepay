package com.truepay.gateway.repository;

import com.truepay.gateway.entity.ApiLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.UUID;

@Repository
public interface ApiLogRepository extends JpaRepository<ApiLog, UUID> {

    Page<ApiLog> findByUsername(String username, Pageable pageable);

    @Query("SELECT l FROM ApiLog l WHERE l.username = :username AND l.timestamp BETWEEN :start AND :end")
    Page<ApiLog> findByUsernameAndTimestampBetween(@Param("username") String username,
                                                   @Param("start") LocalDateTime start,
                                                   @Param("end") LocalDateTime end,
                                                   Pageable pageable);
}