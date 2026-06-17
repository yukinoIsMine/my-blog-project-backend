package com.brewnest.blog.security;

import com.brewnest.blog.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;

	public CustomUserDetailsService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	public UserDetails loadUserByUsername(String email) {
		return userRepository.findByEmail(normalizeEmail(email))
				.map(AuthUserPrincipal::new)
				.orElseThrow(() -> new UsernameNotFoundException("User not found"));
	}

	public AuthUserPrincipal loadById(Long id) {
		return userRepository.findById(id)
				.map(AuthUserPrincipal::new)
				.orElseThrow(() -> new UsernameNotFoundException("User not found"));
	}

	private String normalizeEmail(String email) {
		return email == null ? "" : email.trim().toLowerCase();
	}
}
