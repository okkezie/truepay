# TruePay Swagger UI Access Guide

## Overview
The TruePay API Gateway provides centralized Swagger UI documentation that aggregates endpoints from both the gateway and the core wallet service.

## Access Points

### Gateway Swagger UI (Recommended)
**URL**: http://localhost:8081/swagger-ui.html

This is the main entry point that provides:
- Aggregated view of all APIs
- Gateway Authentication endpoints (OAuth2)
- Wallet Service endpoints (proxied through gateway)

### Available API Groups

1. **All APIs** - Combined view of all endpoints
2. **Gateway Auth** - OAuth2 authentication and authorization endpoints
3. **Wallet Service** - User wallet management, transactions, and account operations

### Direct Core API Swagger UI
**URL**: http://localhost:8080/swagger-ui.html

Direct access to the wallet service documentation (bypasses gateway).

## API Endpoints Summary

### Gateway (Port 8081)
- `/oauth2/**` - OAuth2 authentication endpoints
- `/login`, `/logout` - Login/logout pages
- `/api/v1/**` - Proxied wallet service endpoints

### Core API / Wallet Service (Port 8080)
- `/api/v1/auth/**` - Authentication (register, login, verify email)
  - `POST /api/v1/auth/register` - Register new user
  - `POST /api/v1/auth/login` - User login (returns JWT token)
  - `GET /api/v1/auth/verify-email` - Verify email
- `/api/v1/accounts/**` - Account management
- `/api/v1/wallets/**` - Wallet operations
- `/api/v1/transactions/**` - Transaction management

## Testing the API

### 1. Start Both Services

```bash
# Terminal 1: Start Core API (Wallet Service)
cd /home/okezie/xai/truepay/core-api
mvn spring-boot:run

# Terminal 2: Start Gateway
cd /home/okezie/xai/truepay/gateway
mvn spring-boot:run
```

### 2. Access Swagger UI

Open your browser and navigate to:
- **Gateway**: http://localhost:8081/swagger-ui.html
- **Core API**: http://localhost:8080/swagger-ui.html

### 3. Test Authentication Flow

1. **Register a user**:
   - Endpoint: `POST /api/v1/auth/register`
   - Provide: email, password, firstName, lastName, initialWalletCurrency

2. **Verify email**:
   - Check the console logs for the verification token
   - Endpoint: `GET /api/v1/auth/verify-email?token={token}`

3. **Login**:
   - Endpoint: `POST /api/v1/auth/login`
   - Provide: email, password
   - Receive: JWT accessToken

4. **Use JWT Token**:
   - Click "Authorize" button in Swagger UI
   - Enter: `Bearer {your-jwt-token}`
   - Now you can call authenticated endpoints

## Configuration

### Gateway Configuration
File: `/home/okezie/xai/truepay/gateway/src/main/resources/application.yml`

```yaml
server:
  port: 8081

springdoc:
  swagger-ui:
    enabled: true
    path: /swagger-ui.html
```

### Core API Configuration
File: `/home/okezie/xai/truepay/core-api/src/main/resources/application.yml`

```yaml
server:
  port: 8080

springdoc:
  swagger-ui:
    enabled: true
    path: /swagger-ui.html
```

## Troubleshooting

### Swagger UI not loading
1. Ensure both services are running
2. Check console logs for startup errors
3. Verify ports 8080 and 8081 are not in use

### Authentication issues
1. Ensure you've completed email verification
2. Check that JWT token is properly formatted: `Bearer {token}`
3. Verify token hasn't expired (24 hours validity)

### Gateway routing issues
1. Verify wallet service is running on port 8080
2. Check gateway logs for routing errors
3. Ensure security configuration permits Swagger endpoints

## API Documentation Features

- **Interactive Testing**: Try out endpoints directly from Swagger UI
- **Request/Response Examples**: See sample payloads
- **Schema Definitions**: View request/response models
- **Authentication**: Built-in authorization with JWT tokens
- **Multiple Servers**: Switch between gateway and direct access

## Security Notes

- `/api/v1/auth/**` endpoints are public (no authentication required)
- All other `/api/v1/**` endpoints require JWT authentication
- Swagger UI endpoints are publicly accessible for development
- In production, restrict Swagger UI access

