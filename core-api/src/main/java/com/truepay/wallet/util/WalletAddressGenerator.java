package com.truepay.wallet.util;

import com.truepay.wallet.enums.Currency;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Component
public class WalletAddressGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String ALPHANUMERIC = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    public String generateWalletAddress(Currency currency) {
        StringBuilder sb = new StringBuilder();
        sb.append(currency.name()).append("-");
        
        for (int i = 0; i < 16; i++) {
            int index = RANDOM.nextInt(ALPHANUMERIC.length());
            sb.append(ALPHANUMERIC.charAt(index));
        }
        
        return sb.toString();
    }
}
