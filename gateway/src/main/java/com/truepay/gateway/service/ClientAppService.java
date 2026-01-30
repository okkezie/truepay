package com.truepay.gateway.service;

import com.truepay.gateway.entity.ClientApp;
import com.truepay.gateway.repository.ClientAppRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClientAppService {

    private final ClientAppRepository clientAppRepository;

    public List<ClientApp> getClientAppsByUsername(String username) {
        return clientAppRepository.findByUsername(username);
    }

    public Optional<ClientApp> getClientAppById(UUID id) {
        return clientAppRepository.findById(id);
    }

    public ClientApp createClientApp(ClientApp clientApp) {
        // Generate secret if not provided
        if (clientApp.getSecret() == null || clientApp.getSecret().isEmpty()) {
            clientApp.setSecret(UUID.randomUUID().toString());
        }
        return clientAppRepository.save(clientApp);
    }

    public ClientApp updateClientApp(ClientApp clientApp) {
        return clientAppRepository.save(clientApp);
    }

    public void deleteClientApp(UUID id) {
        clientAppRepository.deleteById(id);
    }

    public Optional<ClientApp> getClientAppBySecret(String secret) {
        return clientAppRepository.findBySecret(secret);
    }
}