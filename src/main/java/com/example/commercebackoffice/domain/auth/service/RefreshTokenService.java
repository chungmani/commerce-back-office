package com.example.commercebackoffice.domain.auth.service;

import com.example.commercebackoffice.common.utils.JwtUtil;
import com.example.commercebackoffice.common.utils.RefreshTokenHasher;
import com.example.commercebackoffice.domain.admin.entity.Admin;
import com.example.commercebackoffice.domain.admin.repository.AdminRepository;
import com.example.commercebackoffice.domain.auth.dto.TokenRefreshResponse;
import com.example.commercebackoffice.domain.auth.entity.RefreshToken;
import com.example.commercebackoffice.domain.auth.respository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final RefreshTokenHasher refreshTokenHasher;
    private final JwtUtil jwtUtil;
    private final AdminRepository adminRepository;

    @Transactional
    public void save(Long adminId, String refreshToken) {

        if (!jwtUtil.validateRefreshToken(refreshToken)) {
            throw new IllegalArgumentException("유효하지 않은 refreshToken 입니다. ");
        }

        if (!adminId.equals(jwtUtil.extractId(refreshToken))) {
            throw new IllegalArgumentException("관리자 ID가 일치하지 않습니다.");
        }

        String tokenHash = refreshTokenHasher.hash(refreshToken);

        Instant expiredAt = jwtUtil.extractExpiration(refreshToken).toInstant();

        RefreshToken token = new RefreshToken(adminId, tokenHash, expiredAt);

        refreshTokenRepository.save(token);
    }

    @Transactional
    public TokenRefreshResponse refresh(String refreshToken) {

        // 1. JWT 자체 검증
        if (!jwtUtil.validateRefreshToken(refreshToken)) {
            throw new IllegalArgumentException("유효하지 않은 Refresh Token입니다.");
        }

        // 2. 토큰 해시 생성
        String tokenHash = refreshTokenHasher.hash(refreshToken);

        // 3. DB 조회 및 락 획득
        RefreshToken savedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 Refresh Token입니다."));

        // 4. 폐기 여부 확인
        if (savedToken.isRevoked()) {
            throw new IllegalArgumentException("이미 사용된 Refresh Token입니다.");
        }

        // 5. DB에 저장된 만료 시간 확인
        if (!savedToken.getExpiresAt().isAfter(Instant.now())) {
            throw new IllegalArgumentException("만료된 Refresh Token입니다.");
        }

        // 6. 관리자 ID 검증
        Long adminId = jwtUtil.extractId(refreshToken);

        if (!savedToken.getAdminId().equals(adminId)) {
            throw new IllegalArgumentException("관리자 정보가 일치하지 않습니다.");
        }

        // 7. 관리자 조회
        Admin admin = adminRepository.findById(adminId)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 관리자입니다."));

        // 8. 관리자 계정 상태 확인
        // 프로젝트의 Admin 상태 필드에 맞춰 활성 계정인지 검증해야 함

        // 9. 새 토큰 발급
        String newAccessToken = jwtUtil.generateAccessToken(
                admin.getEmail(), admin.getId(), admin.getRole()
        );

        String newRefreshToken = jwtUtil.generateRefreshToken(admin.getId());

        // 10. 기존 토큰 폐기
        savedToken.revoke();

        // 11. 새 Refresh Token 저장
        save(admin.getId(), newRefreshToken);

        return new TokenRefreshResponse(newAccessToken, newRefreshToken);
    }

    @Transactional
    public void logout(Long adminId, String refreshToken) {
        // 1. refresh token 검증
        if (!jwtUtil.validateRefreshToken(refreshToken)) {
            throw new IllegalArgumentException("유효하지 않은 Refresh Token입니다.");
        }

        // 2. JWT에서 관리자 ID 추출
        Long tokenAdminId = jwtUtil.extractId(refreshToken);

        // 3. 로그인한 관리자와 토큰 소유자 비교
        if (!adminId.equals(tokenAdminId)) {
            throw new IllegalArgumentException("토큰 소유자가 일치하지 않습니다.");
        }

        // 4. Refresh Token 해시 생성
        String tokenHash = refreshTokenHasher.hash(refreshToken);

        // 5. DB에서 토큰 조회 및 락 획득
        RefreshToken savedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("등록되지 않은 Refresh Token입니다."));

        // 6. DB에 저장된 관리자 ID도 검증
        if (!savedToken.getAdminId().equals(adminId)) {
            throw new IllegalArgumentException("관리자 정보가 일치하지 않습니다.");
        }

        // 7. 토큰 폐기
        savedToken.revoke();
    }
}
