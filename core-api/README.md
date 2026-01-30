# TruePay Wallet Service

A comprehensive wallet management backend service built with Spring Boot, featuring secure JWT authentication, multi-currency wallet support, and fund transfer capabilities.

## Features

- **Account Management**: Create, update, and retrieve user accounts
- **Multi-Currency Wallets**: Support for USD, NGN, EUR, GBP, BTC, ETH, USDT
- **Fund Transfers**: Transfer funds between wallets of the same currency
- **Transaction History**: View transaction history with filtering and pagination
- **Security**: JWT-based authentication and authorization
- **API Documentation**: Swagger/OpenAPI documentation

## Technology Stack

- **Framework**: Spring Boot 3.2.0
- **Language**: Java 17
- **Database**: H2 (in-memory, easily swappable to PostgreSQL)
- **ORM**: Spring Data JPA / Hibernate
- **Security**: Spring Security with JWT
- **API Style**: RESTful with HATEOAS
- **Documentation**: SpringDoc OpenAPI (Swagger)
- **Build Tool**: Maven

## Project Structure

```
src/
├── main/
│   ├── java/com/truepay/wallet/
│   │   ├── config/           # Configuration classes
│   │   ├── controller/       # REST controllers
│   │   ├── dto/              # Data Transfer Objects
│   │   │   ├── request/      # Request DTOs
│   │   │   └── response/     # Response DTOs
│   │   ├── entity/           # JPA entities
│   │   ├── enums/            # Enumerations
│   │   ├── exception/        # Custom exceptions & handlers
│   │   ├── repository/       # JPA repositories
│   │   ├── security/         # Security components
│   │   ├── service/          # Business logic
│   │   └── util/             # Utility classes
│   └── resources/
│       ├── application.yml          # Main configuration
│       ├── application-h2.yml       # H2 profile
│       └── application-postgres.yml # PostgreSQL profile
└── test/
    └── java/com/truepay/wallet/
        ├── controller/       # Controller tests
        ├── integration/      # Integration tests
        └── service/          # Service unit tests
```

## Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.8 or higher

### Running the Application

1. **Clone and build**:
```bash
cd truepay
mvn clean install -DskipTests
```

2. **Run with H2 database** (default):
```bash
mvn spring-boot:run
```

3. **Run with PostgreSQL**:
```bash
# Set environment variables
export POSTGRES_USER=postgres
export POSTGRES_PASSWORD=postgres

# Run with postgres profile
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

### Accessing the Application

- **API Base URL**: `http://localhost:8080`
- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **H2 Console**: `http://localhost:8080/h2-console`
  - JDBC URL: `jdbc:h2:mem:walletdb`
  - Username: `sa`
  - Password: (empty)

## API Endpoints

### Authentication

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/auth/register` | Register new user with initial wallet |
| POST | `/api/v1/auth/login` | Authenticate and get JWT token |

### Accounts

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/accounts/me` | Get current user's account with wallets |
| GET | `/api/v1/accounts/{id}` | Get account by ID |
| PUT | `/api/v1/accounts/{id}` | Update account details |

### Wallets

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/wallets` | Create a new wallet |
| GET | `/api/v1/wallets` | Get all wallets for current user |
| GET | `/api/v1/wallets/{id}` | Get wallet by ID |
| GET | `/api/v1/wallets/{id}/balance` | Get wallet balance |

### Transactions

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/v1/transactions/transfer` | Transfer funds between wallets |
| GET | `/api/v1/transactions/{id}` | Get transaction by ID |
| GET | `/api/v1/transactions/reference/{ref}` | Get transaction by reference |
| GET | `/api/v1/transactions/wallet/{id}` | Get transactions by wallet with filters |
| GET | `/api/v1/transactions/account/{id}` | Get transactions by account with filters |

## API Usage Examples

### 1. Register a New User

```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "password123",
    "firstName": "John",
    "lastName": "Doe",
    "phoneNumber": "+1234567890",
    "address": "123 Main St",
    "initialWalletCurrency": "USD",
    "walletName": "My USD Wallet"
  }'
```

### 2. Login

```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "user@example.com",
    "password": "password123"
  }'
```

### 3. Create a New Wallet

```bash
curl -X POST http://localhost:8080/api/v1/wallets \
  -H "Authorization: Bearer <your-jwt-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "currency": "EUR",
    "name": "My EUR Wallet"
  }'
```

### 4. Get Wallet Balance

```bash
curl -X GET http://localhost:8080/api/v1/wallets/{walletId}/balance \
  -H "Authorization: Bearer <your-jwt-token>"
```

### 5. Transfer Funds

```bash
curl -X POST http://localhost:8080/api/v1/transactions/transfer \
  -H "Authorization: Bearer <your-jwt-token>" \
  -H "Content-Type: application/json" \
  -d '{
    "sourceWalletId": "source-wallet-uuid",
    "destinationWalletId": "destination-wallet-uuid",
    "amount": 100.00,
    "description": "Payment for services"
  }'
```

### 6. Get Transaction History with Filters

```bash
curl -X GET "http://localhost:8080/api/v1/transactions/wallet/{walletId}?type=TRANSFER&status=COMPLETED&page=0&size=20&sortBy=createdAt&sortDir=desc" \
  -H "Authorization: Bearer <your-jwt-token>"
```

## Supported Currencies

| Currency | Description |
|----------|-------------|
| USD | US Dollar |
| NGN | Nigerian Naira |
| EUR | Euro |
| GBP | British Pound |
| BTC | Bitcoin |
| ETH | Ethereum |
| USDT | Tether |

## Database Schema

### Entity Relationships

```
User (1) ─────────────── (1) Account
                              │
                              │ (1:N)
                              │
                           Wallet
                              │
                              │ (1:N)
                              │
                         Transaction
```

### Key Constraints

- Each user has exactly one account
- Each account can have multiple wallets (one per currency)
- Wallets have unique addresses
- Transactions link source and destination wallets
- Fund transfers require matching currencies

## Error Handling

The API returns consistent error responses:

```json
{
  "status": 400,
  "error": "Validation Failed",
  "message": "Request validation failed",
  "path": "/api/v1/auth/register",
  "timestamp": "2024-01-15T10:30:00",
  "fieldErrors": [
    {
      "field": "email",
      "message": "Invalid email format",
      "rejectedValue": "invalid-email"
    }
  ]
}
```

### Error Types

| Status | Error | Description |
|--------|-------|-------------|
| 400 | Validation Failed | Invalid request payload |
| 400 | Insufficient Funds | Not enough balance for transfer |
| 400 | Currency Mismatch | Transfer between different currencies |
| 401 | Unauthorized | Missing or invalid JWT token |
| 403 | Forbidden | Access denied to resource |
| 404 | Not Found | Resource not found |
| 409 | Conflict | Duplicate resource (email, wallet currency) |

## Running Tests

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=AuthServiceTest

# Run integration tests
mvn test -Dtest=WalletIntegrationTest

# Run with coverage report
mvn test jacoco:report
```

## Switching to PostgreSQL

1. Start PostgreSQL and create database:
```sql
CREATE DATABASE walletdb;
```

2. Update environment variables or `application-postgres.yml`:
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/walletdb
    username: postgres
    password: your-password
```

3. Run with postgres profile:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=postgres
```

## Security Notes

- JWT tokens expire after 24 hours
- Passwords are hashed using BCrypt
- All sensitive endpoints require authentication
- Users can only access their own resources (wallets, transactions)
- Pessimistic locking prevents race conditions during transfers

## HATEOAS Links

API responses include hypermedia links for easy navigation:

```json
{
  "data": {
    "content": { ... },
    "_links": {
      "self": { "href": "/api/v1/wallets/123" },
      "balance": { "href": "/api/v1/wallets/123/balance" },
      "transactions": { "href": "/api/v1/transactions/wallet/123" },
      "account": { "href": "/api/v1/accounts/456" }
    }
  }
}
```

## License

This project is licensed under the Apache License 2.0.
