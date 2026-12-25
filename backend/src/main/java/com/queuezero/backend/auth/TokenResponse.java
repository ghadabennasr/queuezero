package com.queuezero.backend.auth;

/** expiresIn is the life of the access token, in seconds. */
public record TokenResponse(String accessToken, String tokenType, long expiresIn, String refreshToken) {
}
