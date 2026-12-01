package com.dibladi.dibladibackend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "password_reset_rate_limits")
public class PasswordResetRateLimit {

    @Id
    @Column(name = "scope_hash", nullable = false, length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String scopeHash;

    @Column(name = "window_started_at", nullable = false)
    private LocalDateTime windowStartedAt;

    @Column(name = "request_count", nullable = false)
    private Integer requestCount;
}
