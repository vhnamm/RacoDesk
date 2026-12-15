package com.hnv.racodesk.security.jwt;

import com.hnv.racodesk.user.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtProvider {

    @Value("${app.jwt.secret}")
    private String secretKey;

    @Value("${app.jwt.access-ttl}")
    private Duration accessTtl;

    private SecretKey signerKey;

    /** Secret là chuỗi Base64 (>= 32 byte sau khi giải mã), thiếu hoặc yếu thì báo lỗi ngay khi khởi động. */
    @PostConstruct
    void init() {
        this.signerKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(secretKey));
    }

    public String generateJwtToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getEmail())
                .claim("role", user.getAuthorities().stream().map(a -> a.getAuthority()).toList())
                .issuer("racodesk")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTtl)))
                .id(UUID.randomUUID().toString())
                .signWith(signerKey, Jwts.SIG.HS256)
                .compact();
    }

    /** Ném JwtException nếu token sai chữ ký, sai định dạng hoặc hết hạn. */
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signerKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
