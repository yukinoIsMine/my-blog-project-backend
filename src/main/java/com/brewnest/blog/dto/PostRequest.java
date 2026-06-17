package com.brewnest.blog.dto;

import com.brewnest.blog.model.PostStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record PostRequest(
		@NotBlank(message = "Title is required")
		@Size(max = 180, message = "Title must be 180 characters or fewer")
		String title,

		@NotBlank(message = "Slug is required")
		@Size(max = 220, message = "Slug must be 220 characters or fewer")
		String slug,

		@Size(max = 500, message = "Summary must be 500 characters or fewer")
		String summary,

		@NotBlank(message = "Content is required")
		String content,

		@NotBlank(message = "Author name is required")
		@Size(max = 120, message = "Author name must be 120 characters or fewer")
		String authorName,

		PostStatus status,
		Instant publishedAt,
		Long categoryId) {
}
