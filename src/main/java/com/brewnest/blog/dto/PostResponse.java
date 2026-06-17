package com.brewnest.blog.dto;

import com.brewnest.blog.model.PostStatus;
import java.time.Instant;

public record PostResponse(
		Long id,
		String title,
		String slug,
		String summary,
		String content,
		String authorName,
		PostStatus status,
		Instant publishedAt,
		Instant createdAt,
		Instant updatedAt,
		CategoryResponse category) {
}
