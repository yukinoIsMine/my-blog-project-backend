package com.brewnest.blog.controller;

import com.brewnest.blog.dto.ApiResponse;
import com.brewnest.blog.dto.PostRequest;
import com.brewnest.blog.dto.PostResponse;
import com.brewnest.blog.model.PostStatus;
import com.brewnest.blog.service.PostService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.brewnest.blog.security.AuthUserPrincipal;

@RestController
@RequestMapping("/api/v1/posts")
public class PostController {

	private final PostService postService;

	public PostController(PostService postService) {
		this.postService = postService;
	}

	@GetMapping
	public ApiResponse<List<PostResponse>> findAll(
			@RequestParam(required = false) PostStatus status,
			@RequestParam(required = false) String categorySlug,
			@RequestParam(required = false) String search,
			@AuthenticationPrincipal AuthUserPrincipal principal) {
		return new ApiResponse<>(postService.findAll(status, categorySlug, search, principal));
	}

	@GetMapping("/{id}")
	public ApiResponse<PostResponse> findById(
			@PathVariable Long id,
			@AuthenticationPrincipal AuthUserPrincipal principal) {
		return new ApiResponse<>(postService.findById(id, principal));
	}

	@GetMapping("/slug/{slug}")
	public ApiResponse<PostResponse> findBySlug(
			@PathVariable String slug,
			@AuthenticationPrincipal AuthUserPrincipal principal) {
		return new ApiResponse<>(postService.findBySlug(slug, principal));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<PostResponse>> create(
			@Valid @RequestBody PostRequest request,
			@AuthenticationPrincipal AuthUserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(new ApiResponse<>(postService.create(request, principal)));
	}

	@PutMapping("/{id}")
	public ApiResponse<PostResponse> update(
			@PathVariable Long id,
			@Valid @RequestBody PostRequest request,
			@AuthenticationPrincipal AuthUserPrincipal principal) {
		return new ApiResponse<>(postService.update(id, request, principal));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		postService.delete(id);
		return ResponseEntity.noContent().build();
	}
}
