package com.example.commercebackoffice.common.utils;

import com.example.commercebackoffice.domain.admin.enums.AdminRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    // 기본 세팅
    public static final String BEARER_PREFIX = "Bearer ";

    private static final long ACCESS_TOKEN_TIME = 15 * 60 * 1000L;
    private static final long REFRESH_TOKEN_TIME = 7 * 24 * 60 * 60 * 1000L;

    private SecretKey key;
    private JwtParser parser;

    @Value("${jwt.secret.key}")
    private String secretKeyString;

    // JwtUtil 빈의 의존성 주입이 완료된 후 JWT 서명키와 파서를 초기화
    @PostConstruct
    public void init() {
        byte[] bytes = Decoders.BASE64.decode(secretKeyString);
        this.key = Keys.hmacShaKeyFor(bytes);
        this.parser = Jwts.parser()
                .verifyWith(this.key)
                .build();
    }

    // Access Token 발급
    public String generateAccessToken(String email, Long adminId, AdminRole role) {
        Date now = new Date();

        return Jwts.builder()
                .claim("email", email)
                .claim("adminId", adminId)
                .claim("role", role.name())
                .claim("tokenType", "ACCESS")
                .issuedAt(now)
                .expiration(new Date(now.getTime() + ACCESS_TOKEN_TIME))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    // Refresh Token 발급
    public String generateRefreshToken(Long adminId) {
        Date now = new Date();

        return Jwts.builder()
                .claim("adminId", adminId)
                .claim("tokenType", "REFRESH")
                .issuedAt(now)
                .expiration(new Date(now.getTime() + REFRESH_TOKEN_TIME))
                .id(UUID.randomUUID().toString())
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    // 서명과 만료 시간 검증
    public boolean validateToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            parser.parseSignedClaims(token); // 만료 여부 검사
            return true;
        } catch (JwtException | IllegalArgumentException exception) {
            return false;
        }
    }

    // Access Token 인지 검사
    public boolean validateAccessToken(String token) {
        if (!validateToken(token)) {
            return false;
        }

        try {
            return "ACCESS".equals(extractAllClaims(token).get("tokenType", String.class));
        } catch (JwtException | IllegalArgumentException exception) {
            return false;
        }
    }

    // Refresh Token 인지 검사
    public boolean validateRefreshToken(String token) {
        if (!validateToken(token)) {
            return false;
        }

        try {
            return "REFRESH".equals(extractAllClaims(token).get("tokenType", String.class));
        } catch (JwtException | IllegalArgumentException exception) {
            return false;
        }
    }

    // 토큰 내용 꺼내기
    private Claims extractAllClaims(String token) {
        return parser.parseSignedClaims(token).getPayload();
    }

    public String extractEmail(String token) {
        return extractAllClaims(token).get("email", String.class);
    }

    public Long extractId(String token) {
        return extractAllClaims(token).get("adminId", Long.class);
    }

    public AdminRole extractRole(String token) {
        String adminRole = extractAllClaims(token).get("role", String.class);
        return AdminRole.valueOf(adminRole);
    }

    public Date extractExpiration(String token) {
        return extractAllClaims(token).getExpiration();
    }
}
