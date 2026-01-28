package com.truepay.wallet.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.modelmapper.ModelMapper;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.truepay.wallet.dto.request.LoginRequest;
import com.truepay.wallet.dto.request.RegisterRequest;
import com.truepay.wallet.dto.response.AuthResponse;
import com.truepay.wallet.dto.response.RegistrationResponse;
import com.truepay.wallet.dto.response.UserResponse;
import com.truepay.wallet.entity.Account;
import com.truepay.wallet.entity.User;
import com.truepay.wallet.entity.Wallet;
import com.truepay.wallet.enums.AccountStatus;
import com.truepay.wallet.enums.Role;
import com.truepay.wallet.enums.WalletStatus;
import com.truepay.wallet.exception.DuplicateResourceException;
import com.truepay.wallet.exception.InvalidOperationException;
import com.truepay.wallet.exception.ResourceNotFoundException;
import com.truepay.wallet.exception.UnauthorizedException;
import com.truepay.wallet.repository.AccountRepository;
import com.truepay.wallet.repository.UserRepository;
import com.truepay.wallet.util.AccountNumberGenerator;
import com.truepay.wallet.util.JwtUtil;
import com.truepay.wallet.util.WalletAddressGenerator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccountNumberGenerator accountNumberGenerator;
    private final WalletAddressGenerator walletAddressGenerator;
    private final ModelMapper modelMapper;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    private static final int VERIFICATION_TOKEN_VALIDITY_HOURS = 24;

    @Transactional
    public RegistrationResponse register(RegisterRequest request) {
        log.info("Registering new user with email: {}", request.getEmail());
        
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("User", "email", request.getEmail());
        }

        // Generate email verification token
        String verificationToken = generateVerificationToken();
        LocalDateTime tokenExpiry = LocalDateTime.now().plusHours(VERIFICATION_TOKEN_VALIDITY_HOURS);

        // Create user
        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .role(Role.USER)
                .enabled(true)
                .emailVerified(false)
                .emailVerificationToken(verificationToken)
                .emailVerificationTokenExpiry(tokenExpiry)
                .build();

        user = userRepository.save(user);

        // Create account
        String accountNumber = generateUniqueAccountNumber();
        Account account = Account.builder()
                .accountNumber(accountNumber)
                .phoneNumber(request.getPhoneNumber())
                .address(request.getAddress())
                .status(AccountStatus.ACTIVE)
                .user(user)
                .build();

        // Create initial wallet
        String walletName = request.getWalletName() != null ? request.getWalletName() 
                : request.getInitialWalletCurrency().name() + " Wallet";
        String walletAddress = generateUniqueWalletAddress(request.getInitialWalletCurrency());
        
        Wallet wallet = Wallet.builder()
                .walletAddress(walletAddress)
                .name(walletName)
                .currency(request.getInitialWalletCurrency())
                .balance(BigDecimal.ZERO)
                .status(WalletStatus.ACTIVE)
                .build();

        account.addWallet(wallet);
        account = accountRepository.save(account);

        log.info("User registered successfully: {} with account: {}", user.getEmail(), accountNumber);
        
        // Log verification token prominently for testing/development
        log.info("=======================================================");
        log.info("EMAIL VERIFICATION CODE for {}: {}", user.getEmail(), verificationToken);
        log.info("Token expires at: {}", tokenExpiry);
        log.info("Verify at: /api/v1/auth/verify-email?token={}", verificationToken);
        log.info("=======================================================");

        // In production, send verification email here
        // emailService.sendVerificationEmail(user.getEmail(), verificationToken);

        return RegistrationResponse.builder()
                .accountId(account.getId())
                .user(mapToUserResponse(user))
                .message("Registration successful. Please verify your email before logging in.")
                .build();
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt for email: {}", request.getEmail());

        try {
            // Authenticate the user
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
            );

            // Get user details
            User user = userRepository.findByEmail(request.getEmail())
                    .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

            // Check if email is verified
            if (!user.isEmailVerified()) {
                throw new UnauthorizedException("Please verify your email before logging in");
            }

            // Get user's account
            Account account = accountRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Account not found for user"));

            // Generate JWT token
            String token = jwtUtil.generateToken(
                    user.getEmail(),
                    user.getId().toString(),
                    account.getId().toString()
            );

            log.info("Login successful for user: {}", user.getEmail());

            return AuthResponse.builder()
                    .accessToken(token)
                    .tokenType("Bearer")
                    .expiresIn(jwtUtil.getExpirationTime() / 1000) // Convert to seconds
                    .accountId(account.getId())
                    .user(mapToUserResponse(user))
                    .build();

        } catch (BadCredentialsException e) {
            log.error("Invalid credentials for email: {}", request.getEmail());
            throw new UnauthorizedException("Invalid email or password");
        }
    }



    @Transactional
    public void verifyEmail(String token) {
        log.info("Verifying email with token: {}", token);

        User user = userRepository.findByEmailVerificationToken(token)
                .orElseThrow(() -> new InvalidOperationException("Invalid verification token"));

        if (user.isEmailVerified()) {
            throw new InvalidOperationException("Email is already verified");
        }

        if (!user.isEmailVerificationTokenValid()) {
            throw new InvalidOperationException("Verification token has expired. Please request a new one.");
        }

        user.setEmailVerified(true);
        user.setEmailVerificationToken(null);
        user.setEmailVerificationTokenExpiry(null);
        userRepository.save(user);

        log.info("Email verified successfully for user: {}", user.getEmail());
    }

    @Transactional
    public void resendVerificationEmail(String email) {
        log.info("Resending verification email to: {}", email);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));

        if (user.isEmailVerified()) {
            throw new InvalidOperationException("Email is already verified");
        }

        // Generate new verification token
        String verificationToken = generateVerificationToken();
        LocalDateTime tokenExpiry = LocalDateTime.now().plusHours(VERIFICATION_TOKEN_VALIDITY_HOURS);

        user.setEmailVerificationToken(verificationToken);
        user.setEmailVerificationTokenExpiry(tokenExpiry);
        userRepository.save(user);

        // Log verification token prominently for testing/development
        log.info("=======================================================");
        log.info("EMAIL VERIFICATION CODE for {}: {}", user.getEmail(), verificationToken);
        log.info("Token expires at: {}", tokenExpiry);
        log.info("Verify at: /api/v1/auth/verify-email?token={}", verificationToken);
        log.info("=======================================================");

        // In production, send verification email here
        // emailService.sendVerificationEmail(user.getEmail(), verificationToken);
    }

    @Transactional
    public void resendVerificationEmailForCurrentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        resendVerificationEmail(email);
    }

    private String generateVerificationToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .enabled(user.isEnabled())
                .emailVerified(user.isEmailVerified())
                .createdAt(user.getCreatedAt())
                .build();
    }

    private String generateUniqueAccountNumber() {
        String accountNumber;
        do {
            accountNumber = accountNumberGenerator.generateAccountNumber();
        } while (accountRepository.existsByAccountNumber(accountNumber));
        return accountNumber;
    }

    private String generateUniqueWalletAddress(com.truepay.wallet.enums.Currency currency) {
        return walletAddressGenerator.generateWalletAddress(currency);
    }
}
