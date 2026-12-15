package com.hnv.racodesk.auth.service.impl;

import com.hnv.racodesk.auth.entity.RefreshToken;
import com.hnv.racodesk.auth.repository.RefreshTokenRepository;
import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.common.utils.CryptoUtil;
import com.hnv.racodesk.user.entity.User;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;
    private final Clock clock;

    @Value("${app.jwt.refresh-ttl}")
    private Duration refreshTtl;

    /** Trả refresh token thô (đặt vào cookie); DB chỉ lưu hash SHA-256. */
    @Transactional
    public String create(User user) {
        String raw = UUID.randomUUID().toString();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(CryptoUtil.sha256(raw));
        refreshToken.setExpiresAt(now().plus(refreshTtl));
        refreshTokenRepository.save(refreshToken);
        return raw;
    }

    @Transactional
    public void revoke(String refreshToken) {
        refreshTokenRepository.deleteByTokenHash(CryptoUtil.sha256(refreshToken));
    }

    @Transactional
    public void revokeAll(Long userId) {
        refreshTokenRepository.deleteByUserId(userId);
    }

    @Transactional
    public User validate(String rawToken) {
        String tokenHash = CryptoUtil.sha256(rawToken);
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> {
                    log.warn("Refresh token không tồn tại: bị giả mạo hoặc đã bị thu hồi (logout)");
                    return new BusinessException(ErrorCode.TOKEN_INVALID);
                });
        if (refreshToken.getExpiresAt().isBefore(now())) {
            refreshTokenRepository.deleteByTokenHash(tokenHash);
            throw new BusinessException(ErrorCode.TOKEN_EXPIRED);
        }
        User user = refreshToken.getUser();
        if (!user.isAccountNonLocked()) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }
        return user;
    }

    /** Giờ thật theo múi của hệ thống (không dùng ngày cố định của profile dev). */
    private LocalDateTime now() {
        return LocalDateTime.now(clock.getZone());
    }
}
