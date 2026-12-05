package com.example.commercebackoffice.domain.auth.controller;

import com.example.commercebackoffice.common.global.ApiResponse;
import com.example.commercebackoffice.common.global.ResponseCode;
import com.example.commercebackoffice.common.security.AdminPrincipal;
import com.example.commercebackoffice.common.utils.JwtUtil;
import com.example.commercebackoffice.domain.admin.entity.Admin;
import com.example.commercebackoffice.domain.admin.service.AdminService;
import com.example.commercebackoffice.domain.auth.dto.*;
import com.example.commercebackoffice.domain.auth.service.RefreshTokenService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final AdminService adminService;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;

    // 로그인
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<LoginResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        Admin admin = adminService.login(request);
        String accessToken = jwtUtil.generateAccessToken(admin.getEmail(), admin.getId(), admin.getRole());
        String refreshToken = jwtUtil.generateRefreshToken(admin.getId());
        refreshTokenService.save(admin.getId(), refreshToken);
        return ResponseEntity.ok(ApiResponse.success(ResponseCode.OK, LoginResponse.from(admin, accessToken, refreshToken)));
    }

    // 로그아웃
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @AuthenticationPrincipal AdminPrincipal principal,
            @Valid @RequestBody LogoutRequest request
            ) {
        refreshTokenService.logout(principal.adminId(), request.refreshToken());
        return ResponseEntity.status(ResponseCode.NO_CONTENT.getStatus()).build();
    }

    // 토큰 재발급
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<TokenRefreshResponse>> refresh(
            @Valid @RequestBody RefreshTokenRequest request
            ) {
        TokenRefreshResponse response = refreshTokenService.refresh(request.refreshToken());

        return ResponseEntity.ok(ApiResponse.success(ResponseCode.OK, response));
    }

}
