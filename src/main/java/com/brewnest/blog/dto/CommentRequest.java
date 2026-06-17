package com.brewnest.blog.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(
		@Size(max = 120, message = "Display name must be 120 characters or fewer")
		String displayName,

		@Email(message = "Email must be valid")
		@Size(max = 180, message = "Email must be 180 characters or fewer")
		String email,

		@NotBlank(message = "Body is required")
		@Size(max = 2000, message = "Body must be 2000 characters or fewer")
		String body) {
}
