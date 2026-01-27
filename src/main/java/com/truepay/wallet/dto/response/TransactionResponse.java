package com.truepay.wallet.dto.response;

import com.truepay.wallet.enums.Currency;
import com.truepay.wallet.enums.TransactionStatus;
import com.truepay.wallet.enums.TransactionType;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransactionResponse {

    private UUID id;
    private String reference;
    private TransactionType type;
    private BigDecimal amount;
    private Currency currency;
    private String description;
    private TransactionStatus status;
    private String failureReason;
    private UUID sourceWalletId;
    private String sourceWalletAddress;
    private UUID destinationWalletId;
    private String destinationWalletAddress;
    private BigDecimal sourceBalanceBefore;
    private BigDecimal sourceBalanceAfter;
    private BigDecimal destinationBalanceBefore;
    private BigDecimal destinationBalanceAfter;
    private LocalDateTime createdAt;
}
