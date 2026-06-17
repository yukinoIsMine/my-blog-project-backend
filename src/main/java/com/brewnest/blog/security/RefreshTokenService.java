package com.brewnest.blog.security;

import com.brewnest.blog.entity.RefreshToken;
import com.brewnest.blog.entity.User;
import com.brewnest.blog.repository.RefreshTokenRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RefreshTokenService {

	private final RefreshTokenRepository refreshTokenRepository;
	private final SecureRandom secureRandom = new SecureRandom();
	private final Duration refreshTokenTtl;

	public RefreshTokenService(
			RefreshTokenRepository refreshTokenRepository,
			@Value("${app.jwt.refresh-token-ttl-days:14}") long refreshTokenTtlDays) {
		this.refreshTokenRepository = refreshTokenRepository;
		this.refreshTokenTtl = Duration.ofDays(refreshTokenTtlDays);
	}

	public IssuedRefreshToken issue(User user) {
		String rawToken = randomToken();
		RefreshToken refreshToken = new RefreshToken();
		refreshToken.setUser(user);
		refreshToken.setTokenHash(hash(rawToken));
		refreshToken.setExpiresAt(Instant.now().plus(refreshTokenTtl));
		refreshTokenRepository.save(refreshToken);
		return new IssuedRefreshToken(rawToken, refreshToken.getExpiresAt(), user);
	}

	public IssuedRefreshToken rotate(String rawToken) {
		RefreshToken refreshToken = requireUsable(rawToken);
		refreshToken.setRevoked(true);
		return issue(refreshToken.getUser());
	}

	public void revoke(String rawToken) {
		refreshTokenRepository.findByTokenHash(hash(rawToken))
				.ifPresent(refreshToken -> refreshToken.setRevoked(true));
	}

	private RefreshToken requireUsable(String rawToken) {
		if (rawToken == null || rawToken.isBlank()) {
			throw new IllegalArgumentException("Missing refresh token");
		}

		RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hash(rawToken))
				.orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

		if (refreshToken.isRevoked() || refreshToken.getExpiresAt().isBefore(Instant.now())
				|| !refreshToken.getUser().isEnabled()) {
			throw new IllegalArgumentException("Invalid refresh token");
		}

		return refreshToken;
	}

	private String randomToken() {
		byte[] bytes = new byte[48];
		secureRandom.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String hash(String value) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception exception) {
			throw new IllegalStateException("Could not hash refresh token", exception);
		}
	}

	public record IssuedRefreshToken(String rawToken, Instant expiresAt, User user) {
	}
}
