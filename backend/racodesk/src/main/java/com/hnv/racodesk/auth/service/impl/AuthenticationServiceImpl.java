package com.hnv.racodesk.auth.service.impl;

import com.hnv.racodesk.auth.dto.ChangePasswordRequest;
import com.hnv.racodesk.auth.dto.LoginRequest;
import com.hnv.racodesk.auth.dto.LoginResponse;
import com.hnv.racodesk.auth.dto.RegisterRequest;
import com.hnv.racodesk.auth.dto.UserResponse;
import com.hnv.racodesk.auth.entity.TokenBlacklist;
import com.hnv.racodesk.auth.entity.TokenBlacklistReason;
import com.hnv.racodesk.auth.repository.TokenBlacklistRepository;
import com.hnv.racodesk.auth.service.AuthenticationService;
import com.hnv.racodesk.common.exception.BusinessException;
import com.hnv.racodesk.common.exception.ConstraintNames;
import com.hnv.racodesk.common.exception.ErrorCode;
import com.hnv.racodesk.security.jwt.JwtProvider;
import com.hnv.racodesk.user.entity.Role;
import com.hnv.racodesk.user.entity.User;
import com.hnv.racodesk.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthenticationServiceImpl implements AuthenticationService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final RefreshTokenService refreshTokenService;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final Clock clock;

    @Override
    public LoginResponse login(LoginRequest loginRequest) {
        User user = findByIdentifier(loginRequest.getIdentifier())
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));
        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        // Kiểm tra sau mật khẩu để không lộ việc tài khoản có tồn tại hay không.
        if (!user.isAccountNonLocked()) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }

        return LoginResponse.builder()
                .accessToken(jwtProvider.generateJwtToken(user))
                .refreshToken(refreshTokenService.create(user))
                .build();
    }

    /** Chỉ tạo tài khoản STUDENT, mã HV + 6 số tăng dần. */
    @Override
    public UserResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String phone = request.getPhone().replaceAll("\\s+", "");
        if (userRepository.existsByEmail(email)) throw new BusinessException(ErrorCode.EMAIL_EXISTS);
        if (userRepository.existsByPhone(phone)) throw new BusinessException(ErrorCode.PHONE_EXISTS);

        String passwordHash = passwordEncoder.encode(request.getPassword());
        // Không @Transactional: lỗi trùng ràng buộc làm transaction rollback-only nên phải thử lại ở ngoài.
        for (int attempt = 1; attempt <= 3; attempt++) {
            User user = new User();
            user.setCode(nextStudentCode());
            user.setFullName(request.getFullName().trim());
            user.setEmail(email);
            user.setPhone(phone);
            user.setPasswordHash(passwordHash);
            user.setRole(Role.STUDENT);
            try {
                return UserResponse.from(userRepository.saveAndFlush(user));
            } catch (DataIntegrityViolationException e) {
                String constraint = ConstraintNames.of(e);
                if (ConstraintNames.USERS_CODE.equals(constraint)) continue; // 2 người đăng ký cùng lúc trùng mã HV
                if (ConstraintNames.USERS_EMAIL.equals(constraint)) throw new BusinessException(ErrorCode.EMAIL_EXISTS);
                if (ConstraintNames.USERS_PHONE.equals(constraint)) throw new BusinessException(ErrorCode.PHONE_EXISTS);
                throw e;
            }
        }
        throw new BusinessException(ErrorCode.INTERNAL_ERROR);
    }

    /** Gọi được cả khi access token đã hết hạn: lúc đó chỉ thu hồi refresh token. */
    @Override
    public void logout(String refreshToken, String accessToken) {
        if (accessToken != null && !accessToken.isBlank()) {
            blacklistAccessToken(accessToken, TokenBlacklistReason.LOGOUT);
        }
        if (refreshToken != null && !refreshToken.isBlank()) {
            refreshTokenService.revoke(refreshToken);
        }
    }

    @Override
    public LoginResponse refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }
        User user = refreshTokenService.validate(refreshToken);
        return LoginResponse.builder().accessToken(jwtProvider.generateJwtToken(user)).build();
    }

    @Override
    public UserResponse getCurrentUser() {
        return UserResponse.from(currentUser());
    }

    /** Đổi xong: access token hiện tại và mọi refresh token bị thu hồi, FE phải đăng nhập lại. */
    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request, String accessToken) {
        User user = userRepository.findById(currentUser().getId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw BusinessException.validation("oldPassword", "Mật khẩu hiện tại không đúng");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw BusinessException.validation("newPassword", "Mật khẩu mới phải khác mật khẩu hiện tại");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        if (accessToken != null) blacklistAccessToken(accessToken, TokenBlacklistReason.PASSWORD_CHANGED);
        refreshTokenService.revokeAll(user.getId());
    }

    /** Đưa jti của access token vào blacklist tới lúc token hết hạn. Token sai/hết hạn thì bỏ qua. */
    private void blacklistAccessToken(String accessToken, TokenBlacklistReason reason) {
        try {
            Claims claims = jwtProvider.parseClaims(accessToken);
            if (tokenBlacklistRepository.existsById(claims.getId())) return;
            userRepository.findByEmail(claims.getSubject()).ifPresent(user ->
                    tokenBlacklistRepository.save(new TokenBlacklist(claims.getId(), user,
                            LocalDateTime.ofInstant(claims.getExpiration().toInstant(), clock.getZone()), reason)));
        } catch (JwtException e) {
            log.info("Bỏ qua access token không hợp lệ/hết hạn khi thu hồi: {}", e.getMessage());
        }
    }

    private User currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof User user)) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED);
        }
        return user;
    }

    /** Email: trim + chữ thường. Số điện thoại: bỏ khoảng trắng. */
    private java.util.Optional<User> findByIdentifier(String identifier) {
        if (identifier.contains("@")) {
            return userRepository.findByEmail(identifier.trim().toLowerCase(Locale.ROOT));
        }
        return userRepository.findByPhone(identifier.replaceAll("\\s+", ""));
    }

    private String nextStudentCode() {
        long next = userRepository.findMaxStudentCode()
                .map(code -> Long.parseLong(code.substring(2)) + 1)
                .orElse(1L);
        return "HV" + String.format("%06d", next);
    }
}
