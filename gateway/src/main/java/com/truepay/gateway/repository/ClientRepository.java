package com.truepay.gateway.repository;

import com.truepay.gateway.entity.Client;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ClientRepository extends JpaRepository<Client, java.util.UUID> {
    Optional<Client> findByClientId(String clientId);
}