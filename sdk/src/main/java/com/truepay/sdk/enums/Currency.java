package com.truepay.sdk.enums;

public enum Currency {
    USD("US Dollar"),
    NGN("Nigerian Naira"),
    EUR("Euro"),
    GBP("British Pound"),
    BTC("Bitcoin"),
    ETH("Ethereum"),
    USDT("Tether");

    private final String description;

    Currency(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}