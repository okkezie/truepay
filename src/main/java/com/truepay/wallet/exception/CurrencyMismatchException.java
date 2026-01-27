package com.truepay.wallet.exception;

import com.truepay.wallet.enums.Currency;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class CurrencyMismatchException extends RuntimeException {

    public CurrencyMismatchException(String message) {
        super(message);
    }

    public CurrencyMismatchException(Currency source, Currency destination) {
        super(String.format("Currency mismatch. Source wallet currency: %s, Destination wallet currency: %s. Transfers must be between wallets of the same currency.", source, destination));
    }
}
