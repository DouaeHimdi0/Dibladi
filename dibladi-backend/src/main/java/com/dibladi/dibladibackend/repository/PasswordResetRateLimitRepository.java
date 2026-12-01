package com.dibladi.dibladibackend.repository;

import com.dibladi.dibladibackend.entity.PasswordResetRateLimit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface PasswordResetRateLimitRepository extends JpaRepository<PasswordResetRateLimit, String> {

    @Modifying
    @Query(value = """
            INSERT INTO password_reset_rate_limits (scope_hash, window_started_at, request_count)
            VALUES (:scopeHash, :currentTime, 1)
            ON DUPLICATE KEY UPDATE
                request_count = IF(window_started_at <= :cutoff, 1, request_count + 1),
                window_started_at = IF(window_started_at <= :cutoff, :currentTime, window_started_at)
            """, nativeQuery = true)
    void increment(@Param("scopeHash") String scopeHash,
                   @Param("currentTime") LocalDateTime currentTime,
                   @Param("cutoff") LocalDateTime cutoff);

}
