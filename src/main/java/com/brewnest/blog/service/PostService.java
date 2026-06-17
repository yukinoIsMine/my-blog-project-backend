package com.brewnest.blog.service;

import com.brewnest.blog.dto.PostRequest;
import com.brewnest.blog.dto.PostResponse;
import com.brewnest.blog.entity.Category;
import com.brewnest.blog.entity.Post;
import com.brewnest.blog.exception.DuplicateResourceException;
import com.brewnest.blog.exception.ResourceNotFoundException;
import com.brewnest.blog.model.PostStatus;
import com.brewnest.blog.model.UserRole;
import com.brewnest.blog.repository.CategoryRepository;
import com.brewnest.blog.repository.PostRepository;
import com.brewnest.blog.security.AuthUserPrincipal;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PostService {

	private final PostRepository postRepository;
	private final CategoryRepository categoryRepository;
	private final CategoryService categoryService;

	public PostService(
			PostRepository postRepository,
			CategoryRepository categoryRepository,
			CategoryService categoryService) {
		this.postRepository = postRepository;
		this.categoryRepository = categoryRepository;
		this.categoryService = categoryService;
	}

	@Transactional(readOnly = true)
	public List<PostResponse> findAll(PostStatus status, String categorySlug, String search, AuthUserPrincipal principal) {
		PostStatus visibleStatus = isAdmin(principal) ? status : PostStatus.PUBLISHED;
		return postRepository.search(visibleStatus, clean(categorySlug), clean(search)).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public PostResponse findById(Long id, AuthUserPrincipal principal) {
		return toResponse(getVisiblePost(id, isAdmin(principal)));
	}

	@Transactional(readOnly = true)
	public PostResponse findBySlug(String slug, AuthUserPrincipal principal) {
		return toResponse(getVisiblePost(slug, isAdmin(principal)));
	}

	public PostResponse create(PostRequest request, AuthUserPrincipal principal) {
		if (postRepository.existsBySlug(request.slug())) {
			throw new DuplicateResourceException("Post slug already exists");
		}

		Post post = new Post();
		applyRequest(post, request, principal);
		return toResponse(postRepository.save(post));
	}

	public PostResponse update(Long id, PostRequest request, AuthUserPrincipal principal) {
		Post post = getPost(id);
		if (postRepository.existsBySlugAndIdNot(request.slug(), id)) {
			throw new DuplicateResourceException("Post slug already exists");
		}

		applyRequest(post, request, principal);
		return toResponse(postRepository.save(post));
	}

	public void delete(Long id) {
		postRepository.delete(getPost(id));
	}

	@Transactional(readOnly = true)
	public Post getPost(Long id) {
		return postRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Post not found"));
	}

	@Transactional(readOnly = true)
	public Post getPublishedPost(Long id) {
		Post post = getPost(id);
		if (post.getStatus() != PostStatus.PUBLISHED) {
			throw new ResourceNotFoundException("Post not found");
		}
		return post;
	}

	private Post getVisiblePost(Long id, boolean admin) {
		Post post = getPost(id);
		if (!admin && post.getStatus() != PostStatus.PUBLISHED) {
			throw new ResourceNotFoundException("Post not found");
		}
		return post;
	}

	private Post getVisiblePost(String slug, boolean admin) {
		Post post = postRepository.findBySlug(slug)
				.orElseThrow(() -> new ResourceNotFoundException("Post not found"));
		if (!admin && post.getStatus() != PostStatus.PUBLISHED) {
			throw new ResourceNotFoundException("Post not found");
		}
		return post;
	}

	private void applyRequest(Post post, PostRequest request, AuthUserPrincipal principal) {
		PostStatus status = request.status() == null ? PostStatus.DRAFT : request.status();

		post.setTitle(request.title());
		post.setSlug(request.slug());
		post.setSummary(request.summary());
		post.setContent(request.content());
		post.setAuthorName(principal == null ? request.authorName() : principal.name());
		post.setStatus(status);
		post.setPublishedAt(resolvePublishedAt(status, request.publishedAt()));
		post.setCategory(resolveCategory(request.categoryId()));
	}

	private Instant resolvePublishedAt(PostStatus status, Instant requestedPublishedAt) {
		if (status != PostStatus.PUBLISHED) {
			return requestedPublishedAt;
		}
		return requestedPublishedAt == null ? Instant.now() : requestedPublishedAt;
	}

	private Category resolveCategory(Long categoryId) {
		if (categoryId == null) {
			return null;
		}
		return categoryRepository.findById(categoryId)
				.orElseThrow(() -> new ResourceNotFoundException("Category not found"));
	}

	private String clean(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return value.trim();
	}

	private boolean isAdmin(AuthUserPrincipal principal) {
		return principal != null && principal.hasRole(UserRole.ADMIN);
	}

	private PostResponse toResponse(Post post) {
		return new PostResponse(
				post.getId(),
				post.getTitle(),
				post.getSlug(),
				post.getSummary(),
				post.getContent(),
				post.getAuthorName(),
				post.getStatus(),
				post.getPublishedAt(),
				post.getCreatedAt(),
				post.getUpdatedAt(),
				categoryService.toResponse(post.getCategory()));
	}
}
