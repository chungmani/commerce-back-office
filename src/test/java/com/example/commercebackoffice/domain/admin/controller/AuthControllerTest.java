package com.example.commercebackoffice.domain.admin.controller;

import com.example.commercebackoffice.common.security.AdminPrincipal;
import com.example.commercebackoffice.domain.admin.enums.AdminRole;
import com.example.commercebackoffice.domain.auth.controller.AuthController;
import com.example.commercebackoffice.domain.auth.dto.LogoutRequest;
import com.example.commercebackoffice.domain.auth.service.RefreshTokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private RefreshTokenService refreshTokenService;

    @InjectMocks
    private AuthController authController;

    @Test
    @DisplayName("로그인된 관리자가 로그아웃하면 Refresh Token 폐기 서비스를 호출한다")
    void logout() {
        // given
        AdminPrincipal principal = new AdminPrincipal(
                1L,
                "test@test.com",
                AdminRole.CS_ADMIN
        );

        String refreshToken = "test-refresh-token";
        LogoutRequest request = new LogoutRequest(refreshToken);

        // when
        ResponseEntity<Void> response =
                authController.logout(principal, request);

        // then
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());

        verify(refreshTokenService, times(1))
                .logout(1L, refreshToken);
    }
}