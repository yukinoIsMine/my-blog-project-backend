package com.brewnest.blog.security;

import com.brewnest.blog.entity.User;
import com.brewnest.blog.model.UserRole;
import java.util.Collection;
import java.util.Set;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class AuthUserPrincipal implements UserDetails {

	private final Long id;
	private final String name;
	private final String email;
	private final String passwordHash;
	private final Set<UserRole> roles;
	private final boolean enabled;

	public AuthUserPrincipal(User user) {
		this.id = user.getId();
		this.name = user.getName();
		this.email = user.getEmail();
		this.passwordHash = user.getPasswordHash();
		this.roles = Set.copyOf(user.getRoles());
		this.enabled = user.isEnabled();
	}

	public Long id() {
		return id;
	}

	public String name() {
		return name;
	}

	public String email() {
		return email;
	}

	public Set<UserRole> roles() {
		return roles;
	}

	public boolean hasRole(UserRole role) {
		return roles.contains(role);
	}

	@Override
	public Collection<? extends GrantedAuthority> getAuthorities() {
		return roles.stream()
				.map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
				.toList();
	}

	@Override
	public String getPassword() {
		return passwordHash;
	}

	@Override
	public String getUsername() {
		return email;
	}

	@Override
	public boolean isEnabled() {
		return enabled;
	}
}
