package com.truepay.wallet.repository;

import com.truepay.wallet.entity.Wallet;
import com.truepay.wallet.enums.Currency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WalletRepository extends JpaRepository<Wallet, UUID> {
    
    Optional<Wallet> findByWalletAddress(String walletAddress);
    
    boolean existsByWalletAddress(String walletAddress);
    
    List<Wallet> findByAccountId(UUID accountId);
    
    boolean existsByAccountIdAndCurrency(UUID accountId, Currency currency);
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w JOIN FETCH w.account a JOIN FETCH a.user WHERE w.id = :id")
    Optional<Wallet> findByIdWithLock(@Param("id") UUID id);
    
    @Query("SELECT w FROM Wallet w JOIN FETCH w.account a JOIN FETCH a.user WHERE w.account.user.id = :userId")
    List<Wallet> findByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT w FROM Wallet w JOIN FETCH w.account a JOIN FETCH a.user WHERE w.id = :id")
    Optional<Wallet> findByIdWithAccountAndUser(@Param("id") UUID id);
}
