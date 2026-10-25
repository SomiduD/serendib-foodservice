package lk.serendib.foodservice.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds,
        UserProfileDto user
) {
}
