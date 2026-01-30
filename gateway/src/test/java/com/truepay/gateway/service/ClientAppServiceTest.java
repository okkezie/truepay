package com.truepay.gateway.service;

import com.truepay.gateway.entity.ClientApp;
import com.truepay.gateway.repository.ClientAppRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ClientAppServiceTest {

    @Mock
    private ClientAppRepository clientAppRepository;

    @InjectMocks
    private ClientAppService clientAppService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetClientAppsByUsername() {
        String username = "testuser";
        List<ClientApp> apps = Arrays.asList(new ClientApp(), new ClientApp());
        when(clientAppRepository.findByUsername(username)).thenReturn(apps);

        List<ClientApp> result = clientAppService.getClientAppsByUsername(username);

        assertEquals(2, result.size());
        verify(clientAppRepository).findByUsername(username);
    }

    @Test
    void testCreateClientApp() {
        ClientApp app = new ClientApp();
        app.setName("Test App");
        when(clientAppRepository.save(any(ClientApp.class))).thenReturn(app);

        ClientApp result = clientAppService.createClientApp(app);

        assertEquals("Test App", result.getName());
        assertNotNull(result.getSecret());
        verify(clientAppRepository).save(app);
    }

    @Test
    void testDeleteClientApp() {
        UUID id = UUID.randomUUID();
        doNothing().when(clientAppRepository).deleteById(id);

        clientAppService.deleteClientApp(id);

        verify(clientAppRepository).deleteById(id);
    }

    @Test
    void testGetClientAppBySecret() {
        String secret = "testsecret";
        ClientApp app = new ClientApp();
        when(clientAppRepository.findBySecret(secret)).thenReturn(Optional.of(app));

        Optional<ClientApp> result = clientAppService.getClientAppBySecret(secret);

        assertTrue(result.isPresent());
        verify(clientAppRepository).findBySecret(secret);
    }
}