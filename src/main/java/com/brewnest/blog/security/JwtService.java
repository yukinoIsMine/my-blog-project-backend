package com.brewnest.blog.security;

import com.brewnest.blog.model.UserRole;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class JwtService {

	private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
	private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();
	private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
	};

	private final ObjectMapper objectMapper;
	private final byte[] secret;
	private final Duration accessTokenTtl;

	public JwtService(
			ObjectMapper objectMapper,
			@Value("${app.jwt.secret}") String secret,
			@Value("${app.jwt.access-token-ttl-minutes:15}") long accessTokenTtlMinutes) {
		this.objectMapper = objectMapper;
		this.secret = secret.getBytes(StandardCharsets.UTF_8);
		this.accessTokenTtl = Duration.ofMinutes(accessTokenTtlMinutes);
	}

	public TokenPair createAccessToken(AuthUserPrincipal principal) {
		Instant issuedAt = Instant.now();
		Instant expiresAt = issuedAt.plus(accessTokenTtl);
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("sub", principal.id().toString());
		payload.put("email", principal.email());
		payload.put("roles", principal.roles().stream().map(UserRole::name).toList());
		payload.put("iat", issuedAt.getEpochSecond());
		payload.put("exp", expiresAt.getEpochSecond());

		return new TokenPair(sign(payload), expiresAt);
	}

	public JwtClaims verify(String token) {
		try {
			String[] parts = token.split("\\.");
			if (parts.length != 3) {
				throw new IllegalArgumentException("Invalid token");
			}

			String signedContent = parts[0] + "." + parts[1];
			byte[] expectedSignature = hmacSha256(signedContent);
			byte[] actualSignature = BASE64_URL_DECODER.decode(parts[2]);
			if (!MessageDigest.isEqual(expectedSignature, actualSignature)) {
				throw new IllegalArgumentException("Invalid token signature");
			}

			Map<String, Object> payload = objectMapper.readValue(
					BASE64_URL_DECODER.decode(parts[1]),
					MAP_TYPE);
			long expiresAt = ((Number) payload.get("exp")).longValue();
			if (Instant.now().isAfter(Instant.ofEpochSecond(expiresAt))) {
				throw new IllegalArgumentException("Token expired");
			}

			Long userId = Long.valueOf((String) payload.get("sub"));
			@SuppressWarnings("unchecked")
			List<String> roles = (List<String>) payload.get("roles");
			return new JwtClaims(userId, (String) payload.get("email"), roles);
		} catch (Exception exception) {
			throw new IllegalArgumentException("Invalid token", exception);
		}
	}

	private String sign(Map<String, Object> payload) {
		try {
			Map<String, String> header = Map.of("alg", "HS256", "typ", "JWT");
			String encodedHeader = BASE64_URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(header));
			String encodedPayload = BASE64_URL_ENCODER.encodeToString(objectMapper.writeValueAsBytes(payload));
			String signedContent = encodedHeader + "." + encodedPayload;
			String signature = BASE64_URL_ENCODER.encodeToString(hmacSha256(signedContent));
			return signedContent + "." + signature;
		} catch (Exception exception) {
			throw new IllegalStateException("Could not sign JWT", exception);
		}
	}

	private byte[] hmacSha256(String value) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secret, "HmacSHA256"));
			return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
		} catch (Exception exception) {
			throw new IllegalStateException("Could not calculate token signature", exception);
		}
	}

	public record TokenPair(String token, Instant expiresAt) {
	}

	public record JwtClaims(Long userId, String email, List<String> roles) {
	}
}
