# TruePay Gateway and Wallet Service

A comprehensive payment gateway and wallet management system with developer console.

## Architecture

- **Gateway**: Spring Cloud Gateway for API routing, authentication, load balancing, and request logging
- **Core API**: Spring Boot wallet service for account and transaction management
- **Developer Console**: Next.js frontend for managing client applications and viewing API logs

## Components

### 1. Core API (Wallet Service)

A comprehensive wallet management backend service built with Spring Boot, featuring secure JWT authentication, multi-currency wallet support, and fund transfer capabilities.

### 2. Gateway

- Routes all API calls to the core service
- Handles authentication and authorization
- Persists request/response logs asynchronously
- Provides endpoints for developer console
- Load balancing and request filtering

### 3. Developer Console

A minimal Next.js frontend for developers to:
- Create and manage client applications with secrets and permissions
- View paginated API request logs with filtering

## Features

- **Account Management**: Create, update, and retrieve user accounts
- **Multi-Currency Wallets**: Support for USD, NGN, EUR, GBP, BTC, ETH, USDT
- **Fund Transfers**: Transfer funds between wallets of the same currency
- **Transaction History**: View transaction history with filtering and pagination
- **Security**: JWT-based authentication and authorization
- **API Logging**: Asynchronous persistence of all request/response logs
- **Developer Tools**: Client app management and log viewing
- **API Documentation**: Swagger/OpenAPI documentation

## Technology Stack

- **Gateway & Core API**: Spring Boot 3.2.0, Java 17, H2/PostgreSQL, Spring Data JPA
- **Frontend**: Next.js 14, React, Material-UI, Axios
- **Build Tools**: Maven, npm

## Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.8 or higher
- Node.js 18+

### Running the System

1. **Start the Core API**:
```bash
cd core-api
mvn spring-boot:run
```

2. **Start the Gateway**:
```bash
cd gateway
mvn spring-boot:run
```

3. **Start the Developer Console**:
```bash
cd developer-console
npm install
npm run dev
```

### Accessing the Applications

- **Gateway API**: `http://localhost:8081`
- **Core API**: Accessible via gateway at `http://localhost:8081/api/v1/**`
- **Swagger UI**: `http://localhost:8081/swagger-ui.html`
- **Developer Console**: `http://localhost:3000`
- **H2 Console**: `http://localhost:8081/h2-console`

## API Endpoints

### Gateway-Specific (Developer Console)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/developer/client-apps` | Get user's client apps |
| POST | `/api/v1/developer/client-apps` | Create client app |
| PUT | `/api/v1/developer/client-apps/{id}` | Update client app |
| DELETE | `/api/v1/developer/client-apps/{id}` | Delete client app |
| GET | `/api/v1/developer/logs` | Get API logs with filters |

### Core API (via Gateway)

See core-api/README.md for detailed wallet API endpoints.

## Database

The gateway uses a separate H2 database for logs and client apps. The core API uses its own database for wallet data.

## Security

- JWT tokens for authentication
- Asynchronous logging without blocking requests
- User-scoped access to logs and client apps

## Testing

```bash
# Test Core API
cd core-api && mvn test

# Test Gateway
cd gateway && mvn test

# Test Frontend (add tests as needed)
cd developer-console && npm test
```