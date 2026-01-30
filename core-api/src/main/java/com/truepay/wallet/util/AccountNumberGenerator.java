package com.truepay.wallet.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class AccountNumberGenerator {

    private static final String ACCOUNT_PREFIX = "TRP";
    private static final SecureRandom RANDOM = new SecureRandom();

    public String generateAccountNumber() {
        long number = Math.abs(RANDOM.nextLong() % 10000000000L);
        return String.format("%s%010d", ACCOUNT_PREFIX, number);
    }
}
