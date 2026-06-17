package com.brewnest.blog.dto;

import com.brewnest.blog.model.CommentStatus;
import java.time.Instant;

public record CommentResponse(
		Long id,
		Long postId,
		String displayName,
		String email,
		String body,
		CommentStatus status,
		Instant createdAt) {
}
