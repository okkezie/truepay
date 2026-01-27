package com.truepay.wallet.entity;

import com.truepay.wallet.enums.Currency;
import com.truepay.wallet.enums.TransactionStatus;
import com.truepay.wallet.enums.TransactionType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "transactions", indexes = {
    @Index(name = "idx_transaction_source_wallet", columnList = "source_wallet_id"),
    @Index(name = "idx_transaction_dest_wallet", columnList = "destination_wallet_id"),
    @Index(name = "idx_transaction_reference", columnList = "reference"),
    @Index(name = "idx_transaction_created_at", columnList = "created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction extends BaseEntity {

    @Column(nullable = false, unique = true, length = 50)
    private String reference;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    @Column(nullable = false, precision = 20, scale = 8)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Currency currency;

    @Column(length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.PENDING;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_wallet_id")
    private Wallet sourceWallet;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_wallet_id")
    private Wallet destinationWallet;

    @Column(name = "source_balance_before", precision = 20, scale = 8)
    private BigDecimal sourceBalanceBefore;

    @Column(name = "source_balance_after", precision = 20, scale = 8)
    private BigDecimal sourceBalanceAfter;

    @Column(name = "destination_balance_before", precision = 20, scale = 8)
    private BigDecimal destinationBalanceBefore;

    @Column(name = "destination_balance_after", precision = 20, scale = 8)
    private BigDecimal destinationBalanceAfter;
}
