package com.brewnest.blog.controller;

import com.brewnest.blog.dto.ApiResponse;
import com.brewnest.blog.dto.AuthResponse;
import com.brewnest.blog.dto.LoginRequest;
import com.brewnest.blog.dto.RegisterRequest;
import com.brewnest.blog.dto.UserResponse;
import com.brewnest.blog.entity.User;
import com.brewnest.blog.exception.DuplicateResourceException;
import com.brewnest.blog.model.UserRole;
import com.brewnest.blog.repository.UserRepository;
import com.brewnest.blog.security.AuthUserPrincipal;
import com.brewnest.blog.security.CustomUserDetailsService;
import com.brewnest.blog.security.JwtService;
import com.brewnest.blog.security.RefreshTokenService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

	private final AuthenticationManager authenticationManager;
	private final CustomUserDetailsService userDetailsService;
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;
	private final String refreshCookieName;
	private final boolean refreshCookieSecure;
	private final String refreshCookieSameSite;
	private final Duration refreshCookieMaxAge;

	public AuthController(
			AuthenticationManager authenticationManager,
			CustomUserDetailsService userDetailsService,
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			JwtService jwtService,
			RefreshTokenService refreshTokenService,
			@Value("${app.auth.refresh-cookie-name:refreshToken}") String refreshCookieName,
			@Value("${app.auth.refresh-cookie-secure:false}") boolean refreshCookieSecure,
			@Value("${app.auth.refresh-cookie-same-site:Lax}") String refreshCookieSameSite,
			@Value("${app.jwt.refresh-token-ttl-days:14}") long refreshTokenTtlDays) {
		this.authenticationManager = authenticationManager;
		this.userDetailsService = userDetailsService;
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.refreshTokenService = refreshTokenService;
		this.refreshCookieName = refreshCookieName;
		this.refreshCookieSecure = refreshCookieSecure;
		this.refreshCookieSameSite = refreshCookieSameSite;
		this.refreshCookieMaxAge = Duration.ofDays(refreshTokenTtlDays);
	}

	@PostMapping("/register")
	public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
		String email = normalizeEmail(request.email());
		if (userRepository.existsByEmail(email)) {
			throw new DuplicateResourceException("Email is already registered");
		}

		User user = new User();
		user.setName(request.name().trim());
		user.setEmail(email);
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		user.setRoles(Set.of(UserRole.USER));
		user = userRepository.save(user);

		return issueSession(user, HttpStatus.CREATED);
	}

	@PostMapping("/login")
	public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
		String email = normalizeEmail(request.email());
		authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
		User user = userRepository.findByEmail(email)
				.orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
		return issueSession(user, HttpStatus.OK);
	}

	@PostMapping("/refresh")
	public ResponseEntity<ApiResponse<AuthResponse>> refresh(HttpServletRequest request) {
		String refreshToken = readRefreshCookie(request);
		RefreshTokenService.IssuedRefreshToken rotatedToken;
		try {
			rotatedToken = refreshTokenService.rotate(refreshToken);
		} catch (IllegalArgumentException exception) {
			throw new BadCredentialsException("Invalid refresh token");
		}

		AuthUserPrincipal principal = userDetailsService.loadById(rotatedToken.user().getId());
		JwtService.TokenPair accessToken = jwtService.createAccessToken(principal);
		AuthResponse response = new AuthResponse(toUserResponse(principal), accessToken.token(), accessToken.expiresAt());

		return ResponseEntity.ok()
				.header(HttpHeaders.SET_COOKIE, refreshCookie(rotatedToken.rawToken()).toString())
				.body(new ApiResponse<>(response));
	}

	@GetMapping("/me")
	public ApiResponse<UserResponse> me(@AuthenticationPrincipal AuthUserPrincipal principal) {
		return new ApiResponse<>(toUserResponse(principal));
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(HttpServletRequest request) {
		String refreshToken = readRefreshCookie(request);
		if (refreshToken != null && !refreshToken.isBlank()) {
			refreshTokenService.revoke(refreshToken);
		}

		return ResponseEntity.noContent()
				.header(HttpHeaders.SET_COOKIE, clearRefreshCookie().toString())
				.build();
	}

	private String readRefreshCookie(HttpServletRequest request) {
		Cookie[] cookies = request.getCookies();
		if (cookies == null) {
			return null;
		}

		for (Cookie cookie : cookies) {
			if (refreshCookieName.equals(cookie.getName())) {
				return cookie.getValue();
			}
		}

		return null;
	}

	private ResponseEntity<ApiResponse<AuthResponse>> issueSession(User user, HttpStatus status) {
		RefreshTokenService.IssuedRefreshToken refreshToken = refreshTokenService.issue(user);
		AuthUserPrincipal principal = new AuthUserPrincipal(user);
		JwtService.TokenPair accessToken = jwtService.createAccessToken(principal);
		AuthResponse response = new AuthResponse(toUserResponse(principal), accessToken.token(), accessToken.expiresAt());

		return ResponseEntity.status(status)
				.header(HttpHeaders.SET_COOKIE, refreshCookie(refreshToken.rawToken()).toString())
				.body(new ApiResponse<>(response));
	}

	private ResponseCookie refreshCookie(String refreshToken) {
		return ResponseCookie.from(refreshCookieName, refreshToken)
				.httpOnly(true)
				.secure(refreshCookieSecure)
				.sameSite(refreshCookieSameSite)
				.path("/api/v1/auth")
				.maxAge(refreshCookieMaxAge)
				.build();
	}

	private ResponseCookie clearRefreshCookie() {
		return ResponseCookie.from(refreshCookieName, "")
				.httpOnly(true)
				.secure(refreshCookieSecure)
				.sameSite(refreshCookieSameSite)
				.path("/api/v1/auth")
				.maxAge(Duration.ZERO)
				.build();
	}

	private UserResponse toUserResponse(AuthUserPrincipal principal) {
		return new UserResponse(principal.id(), principal.name(), principal.email(), principal.roles());
	}

	private String normalizeEmail(String email) {
		return email == null ? "" : email.trim().toLowerCase();
	}
}
