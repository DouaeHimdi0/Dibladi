package com.dibladi.dibladibackend.repository;

import com.dibladi.dibladibackend.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import jakarta.persistence.LockModeType;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    long countByUserId(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PasswordResetToken> findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(
            String tokenHash, LocalDateTime now);

    @Modifying
    @Query("update PasswordResetToken token set token.usedAt = :usedAt "
            + "where token.id = :tokenId and token.usedAt is null and token.expiresAt > :usedAt")
    int markUsedIfStillValid(@Param("tokenId") Long tokenId, @Param("usedAt") LocalDateTime usedAt);

    @Modifying
    @Query("delete from PasswordResetToken token where token.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);
}
