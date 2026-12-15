package com.hnv.racodesk.auth.entity;

import com.hnv.racodesk.user.entity.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "token_blacklist")
@Getter
@Setter
@NoArgsConstructor
public class TokenBlacklist {

    /** jti (UUID) của access token bị thu hồi. */
    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private String jti;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Bằng thời điểm hết hạn của access token; sau mốc này có thể xóa dòng. */
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TokenBlacklistReason reason;

    /** DB tự gán (DEFAULT CURRENT_TIMESTAMP). */
    @Column(name = "revoked_at", insertable = false, updatable = false)
    private LocalDateTime revokedAt;

    public TokenBlacklist(String jti, User user, LocalDateTime expiresAt, TokenBlacklistReason reason) {
        this.jti = jti;
        this.user = user;
        this.expiresAt = expiresAt;
        this.reason = reason;
    }
}
