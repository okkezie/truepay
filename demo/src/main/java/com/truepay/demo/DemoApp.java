package com.truepay.demo;

import com.truepay.sdk.TruePayClient;
import com.truepay.sdk.dto.*;
import com.truepay.sdk.dto.request.CreateWalletRequest;
import com.truepay.sdk.dto.request.LoginRequest;
import com.truepay.sdk.dto.request.RegisterRequest;
import com.truepay.sdk.dto.request.TransferRequest;
import com.truepay.sdk.enums.Currency;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;

public class DemoApp {

    private static final String BASE_URL = "http://localhost:8080"; // Adjust if needed

    public static void main(String[] args) {
        TruePayClient client = new TruePayClient(BASE_URL);
        Scanner scanner = new Scanner(System.in);

        System.out.println("Welcome to TruePay Wallet Demo");

        while (true) {
            System.out.println("\nChoose an option:");
            System.out.println("1. Register a new user");
            System.out.println("2. Login");
            System.out.println("3. Verify email");
            System.out.println("4. Resend verification email");
            System.out.println("5. Get current account");
            System.out.println("6. Create wallet");
            System.out.println("7. Get wallets");
            System.out.println("8. Get wallet balance");
            System.out.println("9. Transfer funds");
            System.out.println("10. Get transactions");
            System.out.println("11. Exit");

            int choice = scanner.nextInt();
            scanner.nextLine(); // consume newline

            try {
                switch (choice) {
                    case 1:
                        registerUser(client, scanner);
                        break;
                    case 2:
                        loginUser(client, scanner);
                        break;
                    case 3:
                        verifyEmail(client, scanner);
                        break;
                    case 4:
                        resendVerificationEmail(client, scanner);
                        break;
                    case 5:
                        getCurrentAccount(client);
                        break;
                    case 6:
                        createWallet(client, scanner);
                        break;
                    case 7:
                        getWallets(client);
                        break;
                    case 8:
                        getWalletBalance(client, scanner);
                        break;
                    case 9:
                        transferFunds(client, scanner);
                        break;
                    case 10:
                        getTransactions(client, scanner);
                        break;
                    case 11:
                        System.out.println("Exiting...");
                        return;
                    default:
                        System.out.println("Invalid choice");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    private static void registerUser(TruePayClient client, Scanner scanner) {
        System.out.println("Enter email:");
        String email = scanner.nextLine();
        System.out.println("Enter password:");
        String password = scanner.nextLine();
        System.out.println("Enter first name:");
        String firstName = scanner.nextLine();
        System.out.println("Enter last name:");
        String lastName = scanner.nextLine();
        System.out.println("Enter phone (optional):");
        String phone = scanner.nextLine();
        System.out.println("Enter address (optional):");
        String address = scanner.nextLine();
        System.out.println("Enter initial wallet currency (USD, NGN, EUR, etc.):");
        String currencyStr = scanner.nextLine();
        Currency currency = Currency.valueOf(currencyStr.toUpperCase());

        RegisterRequest request = RegisterRequest.builder()
                .email(email)
                .password(password)
                .firstName(firstName)
                .lastName(lastName)
                .phoneNumber(phone.isEmpty() ? null : phone)
                .address(address.isEmpty() ? null : address)
                .initialWalletCurrency(currency)
                .build();

        ApiResponse<RegistrationResponse> response = client.register(request);
        System.out.println("Registration successful: " + response.getData().getMessage());
    }

    private static void loginUser(TruePayClient client, Scanner scanner) {
        System.out.println("Enter email:");
        String email = scanner.nextLine();
        System.out.println("Enter password:");
        String password = scanner.nextLine();

        LoginRequest request = LoginRequest.builder()
                .email(email)
                .password(password)
                .build();

        try {
            ApiResponse<AuthResponse> response = client.login(request);
            if (response.isSuccess() && response.getData() != null) {
                System.out.println("Login successful: " + response.getData().getUser().getEmail());
            } else {
                System.out.println("Login failed: " + response.getMessage());
            }
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void getCurrentAccount(TruePayClient client) {
        ApiResponse<AccountResponse> response = client.getCurrentUserAccount();
        AccountResponse account = response.getData();
        System.out.println("Response: " + response);
        System.out.println("Account: " + account.getFirstName() + " " + account.getLastName());
        System.out.println("Wallets: " + account.getWallets().size());
    }

    private static void createWallet(TruePayClient client, Scanner scanner) {
        System.out.println("Enter currency:");
        String currencyStr = scanner.nextLine();
        Currency currency = Currency.valueOf(currencyStr.toUpperCase());
        System.out.println("Enter wallet name (optional):");
        String name = scanner.nextLine();

        CreateWalletRequest request = CreateWalletRequest.builder()
                .currency(currency)
                .name(name.isEmpty() ? null : name)
                .build();

        ApiResponse<WalletResponse> response = client.createWallet(request);
        WalletResponse wallet = response.getData();
        System.out.println("Wallet created: " + wallet.getWalletAddress());
    }

    private static void getWallets(TruePayClient client) {
        ApiResponse<List<WalletResponse>> response = client.getCurrentUserWallets();
        List<WalletResponse> wallets = response.getData();
        for (WalletResponse wallet : wallets) {
            System.out.println("Wallet: " + wallet.getCurrency() + " - " + wallet.getBalance());
        }
    }

    private static void getWalletBalance(TruePayClient client, Scanner scanner) {
        System.out.println("Enter wallet ID:");
        UUID walletId = UUID.fromString(scanner.nextLine());

        ApiResponse<BalanceResponse> response = client.getWalletBalance(walletId);
        BalanceResponse balance = response.getData();
        System.out.println("Balance: " + balance.getBalance() + " " + balance.getCurrency());
    }

    private static void transferFunds(TruePayClient client, Scanner scanner) {
        System.out.println("Enter source wallet ID:");
        UUID sourceId = UUID.fromString(scanner.nextLine());
        System.out.println("Enter destination wallet ID:");
        UUID destId = UUID.fromString(scanner.nextLine());
        System.out.println("Enter amount:");
        BigDecimal amount = new BigDecimal(scanner.nextLine());
        System.out.println("Enter description (optional):");
        String desc = scanner.nextLine();

        TransferRequest request = TransferRequest.builder()
                .sourceWalletId(sourceId)
                .destinationWalletId(destId)
                .amount(amount)
                .description(desc.isEmpty() ? null : desc)
                .build();

        ApiResponse<TransactionResponse> response = client.transfer(request);
        TransactionResponse tx = response.getData();
        System.out.println("Transfer successful: " + tx.getReference());
    }

    private static void verifyEmail(TruePayClient client, Scanner scanner) {
        System.out.println("Enter verification token:");
        String token = scanner.nextLine();

        try {
            ApiResponse<Void> response = client.verifyEmail(token);
            if (response.isSuccess()) {
                System.out.println("Email verified successfully!");
            } else {
                System.out.println("Email verification failed: " + response.getMessage());
            }
        } catch (Exception e) {
            System.out.println("Error verifying email: " + e.getMessage());
        }
    }

    private static void resendVerificationEmail(TruePayClient client, Scanner scanner) {
        System.out.println("Enter email address:");
        String email = scanner.nextLine();

        try {
            ApiResponse<Void> response = client.resendVerificationEmail(email);
            if (response.isSuccess()) {
                System.out.println("Verification email sent successfully!");
            } else {
                System.out.println("Failed to send verification email: " + response.getMessage());
            }
        } catch (Exception e) {
            System.out.println("Error sending verification email: " + e.getMessage());
        }
    }

    private static void getTransactions(TruePayClient client, Scanner scanner) {
        System.out.println("Enter wallet ID:");
        UUID walletId = UUID.fromString(scanner.nextLine());

        PagedResponse<TransactionResponse> response = client.getTransactionsByWalletId(walletId, null, null, null, null, 0, 10, "createdAt", "desc");
        List<TransactionResponse> txs = response.getContent();
        for (TransactionResponse tx : txs) {
            System.out.println("Tx: " + tx.getReference() + " - " + tx.getAmount() + " " + tx.getCurrency());
        }
    }
}