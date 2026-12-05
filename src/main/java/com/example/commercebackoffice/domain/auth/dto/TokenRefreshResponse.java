package com.example.commercebackoffice.domain.auth.dto;

public record TokenRefreshResponse(

        String accessToken,
        String refreshToken
) {
}
