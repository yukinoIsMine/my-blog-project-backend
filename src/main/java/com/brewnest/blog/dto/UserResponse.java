package com.brewnest.blog.dto;

import com.brewnest.blog.model.UserRole;
import java.util.Set;

public record UserResponse(
		Long id,
		String name,
		String email,
		Set<UserRole> roles) {
}
