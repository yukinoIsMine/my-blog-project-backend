package com.brewnest.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
		@NotBlank(message = "Name is required")
		@Size(max = 120, message = "Name must be 120 characters or fewer")
		String name,

		@NotBlank(message = "Slug is required")
		@Size(max = 160, message = "Slug must be 160 characters or fewer")
		String slug,

		@Size(max = 500, message = "Description must be 500 characters or fewer")
		String description) {
}
