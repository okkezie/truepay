package com.truepay.sdk.dto;

import com.truepay.sdk.enums.Currency;
import com.truepay.sdk.enums.WalletStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WalletResponse {

    private UUID id;
    private String walletAddress;
    private String name;
    private Currency currency;
    private BigDecimal balance;
    private WalletStatus status;
    private UUID accountId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}