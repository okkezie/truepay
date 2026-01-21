package com.truepay.wallet.repository;

import com.truepay.wallet.entity.Transaction;
import com.truepay.wallet.enums.TransactionStatus;
import com.truepay.wallet.enums.TransactionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {
    
    Optional<Transaction> findByReference(String reference);
    
    boolean existsByReference(String reference);
    
    @Query("SELECT t FROM Transaction t WHERE t.sourceWallet.id = :walletId OR t.destinationWallet.id = :walletId")
    Page<Transaction> findByWalletId(@Param("walletId") UUID walletId, Pageable pageable);
    
    @Query("SELECT t FROM Transaction t WHERE t.sourceWallet.account.id = :accountId OR t.destinationWallet.account.id = :accountId")
    Page<Transaction> findByAccountId(@Param("accountId") UUID accountId, Pageable pageable);
    
    @Query("SELECT t FROM Transaction t WHERE " +
           "(t.sourceWallet.id = :walletId OR t.destinationWallet.id = :walletId) " +
           "AND (:type IS NULL OR t.type = :type) " +
           "AND (:status IS NULL OR t.status = :status) " +
           "AND (:startDate IS NULL OR t.createdAt >= :startDate) " +
           "AND (:endDate IS NULL OR t.createdAt <= :endDate)")
    Page<Transaction> findByWalletIdWithFilters(
            @Param("walletId") UUID walletId,
            @Param("type") TransactionType type,
            @Param("status") TransactionStatus status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);
    
    @Query("SELECT t FROM Transaction t WHERE " +
           "(t.sourceWallet.account.id = :accountId OR t.destinationWallet.account.id = :accountId) " +
           "AND (:type IS NULL OR t.type = :type) " +
           "AND (:status IS NULL OR t.status = :status) " +
           "AND (:startDate IS NULL OR t.createdAt >= :startDate) " +
           "AND (:endDate IS NULL OR t.createdAt <= :endDate)")
    Page<Transaction> findByAccountIdWithFilters(
            @Param("accountId") UUID accountId,
            @Param("type") TransactionType type,
            @Param("status") TransactionStatus status,
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);
    
    @Query("SELECT t FROM Transaction t " +
           "LEFT JOIN FETCH t.sourceWallet sw LEFT JOIN FETCH sw.account sa LEFT JOIN FETCH sa.user " +
           "LEFT JOIN FETCH t.destinationWallet dw LEFT JOIN FETCH dw.account da LEFT JOIN FETCH da.user " +
           "WHERE t.id = :id")
    Optional<Transaction> findByIdWithWallets(@Param("id") UUID id);
    
    @Query("SELECT t FROM Transaction t " +
           "LEFT JOIN FETCH t.sourceWallet sw LEFT JOIN FETCH sw.account sa LEFT JOIN FETCH sa.user " +
           "LEFT JOIN FETCH t.destinationWallet dw LEFT JOIN FETCH dw.account da LEFT JOIN FETCH da.user " +
           "WHERE t.reference = :reference")
    Optional<Transaction> findByReferenceWithWallets(@Param("reference") String reference);
}
