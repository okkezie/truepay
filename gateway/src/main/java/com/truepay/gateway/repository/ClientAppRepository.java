package com.truepay.gateway.repository;

import com.truepay.gateway.entity.ClientApp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ClientAppRepository extends JpaRepository<ClientApp, UUID> {

    List<ClientApp> findByUsername(String username);

    Optional<ClientApp> findBySecret(String secret);
}