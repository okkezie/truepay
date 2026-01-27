# API Gateway for TruePay Wallet Service

This is an API gateway built with Spring Cloud Gateway that serves as a pass-through proxy for the TruePay wallet management and transaction API.

## Features

- **Pass-through Proxy**: Routes all `/api/v1/**` requests to the backend wallet service.
- **Load Balancing**: Supports round-robin load balancing across multiple backend servers.
- **Logging**: Logs all incoming requests and outgoing responses.
- **Asynchronous & Concurrent**: Built on reactive Spring WebFlux for non-blocking operations.
- **Swagger UI**: Provides API documentation at `/swagger-ui.html`.
- **H2 Database**: Includes H2 for potential future use (currently not utilized).

## Configuration

### Backend Servers

Configure the backend wallet service URLs in `application.yml`:

```yaml
wallet-service:
  ribbon:
    listOfServers: http://localhost:8080,http://localhost:8081
```

### Load Balancing

The gateway uses round-robin load balancing by default. This can be configured in `application.yml`:

```yaml
spring:
  cloud:
    loadbalancer:
      configurations:
        default:
          type: round-robin
```

## Running the Gateway

1. Ensure the backend wallet service is running on the configured URLs.
2. Run the gateway application:

```bash
mvn spring-boot:run
```

The gateway will start on port 8081 by default.

## API Documentation

The Swagger UI is available at `http://localhost:8081/swagger-ui.html`, displaying all endpoints from the upstream services.

## API Endpoints

The gateway exposes the same endpoints as the backend service under `/api/v1/**`:

- Account Management: `/api/v1/accounts/**`
- Authentication: `/api/v1/auth/**`
- Transactions: `/api/v1/transactions/**`
- Wallets: `/api/v1/wallets/**`

## Testing

Run the tests:

```bash
mvn test
```

## Security

Currently, the gateway operates without authentication. OAuth 2.0 support can be added by configuring Spring Security OAuth2 Authorization Server and Client.

## Dependencies

- Spring Boot 3.2.0
- Spring Cloud Gateway
- Spring Cloud LoadBalancer
- H2 Database
- SpringDoc OpenAPI (for Swagger UI)
- Lombok