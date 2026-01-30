package com.truepay.wallet.repository;

import com.truepay.wallet.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface AccountRepository extends JpaRepository<Account, UUID> {
    
    Optional<Account> findByAccountNumber(String accountNumber);
    
    boolean existsByAccountNumber(String accountNumber);
    
    @Query("SELECT a FROM Account a JOIN FETCH a.user LEFT JOIN FETCH a.wallets WHERE a.id = :id")
    Optional<Account> findByIdWithWallets(@Param("id") UUID id);
    
    @Query("SELECT a FROM Account a JOIN FETCH a.user WHERE a.user.id = :userId")
    Optional<Account> findByUserId(@Param("userId") UUID userId);
    
    @Query("SELECT a FROM Account a JOIN FETCH a.user LEFT JOIN FETCH a.wallets WHERE a.user.id = :userId")
    Optional<Account> findByUserIdWithWallets(@Param("userId") UUID userId);
    
    @Query("SELECT a FROM Account a JOIN FETCH a.user WHERE a.id = :id")
    Optional<Account> findByIdWithUser(@Param("id") UUID id);
}
