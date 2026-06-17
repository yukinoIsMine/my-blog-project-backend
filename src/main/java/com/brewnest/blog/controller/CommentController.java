package com.brewnest.blog.controller;

import com.brewnest.blog.dto.ApiResponse;
import com.brewnest.blog.dto.CommentRequest;
import com.brewnest.blog.dto.CommentResponse;
import com.brewnest.blog.model.CommentStatus;
import com.brewnest.blog.service.CommentService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.brewnest.blog.security.AuthUserPrincipal;

@RestController
@RequestMapping("/api/v1")
public class CommentController {

	private final CommentService commentService;

	public CommentController(CommentService commentService) {
		this.commentService = commentService;
	}

	@GetMapping("/posts/{postId}/comments")
	public ApiResponse<List<CommentResponse>> findForPost(
			@PathVariable Long postId,
			@RequestParam(required = false) CommentStatus status,
			@AuthenticationPrincipal AuthUserPrincipal principal) {
		return new ApiResponse<>(commentService.findForPost(postId, status, principal));
	}

	@PostMapping("/posts/{postId}/comments")
	public ResponseEntity<ApiResponse<CommentResponse>> create(
			@PathVariable Long postId,
			@Valid @RequestBody CommentRequest request,
			@AuthenticationPrincipal AuthUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(new ApiResponse<>(commentService.create(postId, request, principal)));
	}

	@PatchMapping("/comments/{id}/approve")
	public ApiResponse<CommentResponse> approve(@PathVariable Long id) {
		return new ApiResponse<>(commentService.approve(id));
	}

	@DeleteMapping("/comments/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		commentService.delete(id);
		return ResponseEntity.noContent().build();
	}
}
