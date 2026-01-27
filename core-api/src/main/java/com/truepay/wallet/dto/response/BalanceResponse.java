package com.truepay.wallet.dto.response;

import com.truepay.wallet.enums.Currency;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BalanceResponse {

    private UUID walletId;
    private String walletAddress;
    private Currency currency;
    private BigDecimal balance;
    private LocalDateTime asOf;
}
