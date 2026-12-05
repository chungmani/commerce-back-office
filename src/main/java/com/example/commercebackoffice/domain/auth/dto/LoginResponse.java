package com.example.commercebackoffice.domain.auth.dto;

import com.example.commercebackoffice.domain.admin.entity.Admin;

public record LoginResponse(
        Long id,
        String email,
        String accessToken,
        String refreshToken
) {
    public static LoginResponse from(Admin admin, String accessToken, String refreshToken) {
        return new LoginResponse(
                admin.getId(),
                admin.getEmail(),
                accessToken,
                refreshToken
        );
    }
}
