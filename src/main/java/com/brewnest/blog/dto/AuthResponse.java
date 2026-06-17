package com.brewnest.blog.dto;

import java.time.Instant;

public record AuthResponse(
		UserResponse user,
		String accessToken,
		Instant expiresAt) {
}
