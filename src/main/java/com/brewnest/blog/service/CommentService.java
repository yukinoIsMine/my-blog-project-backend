package com.brewnest.blog.service;

import com.brewnest.blog.dto.CommentRequest;
import com.brewnest.blog.dto.CommentResponse;
import com.brewnest.blog.entity.Comment;
import com.brewnest.blog.entity.Post;
import com.brewnest.blog.model.UserRole;
import com.brewnest.blog.exception.ResourceNotFoundException;
import com.brewnest.blog.model.CommentStatus;
import com.brewnest.blog.repository.CommentRepository;
import com.brewnest.blog.repository.UserRepository;
import com.brewnest.blog.security.AuthUserPrincipal;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CommentService {

	private final CommentRepository commentRepository;
	private final PostService postService;
	private final UserRepository userRepository;

	public CommentService(
			CommentRepository commentRepository,
			PostService postService,
			UserRepository userRepository) {
		this.commentRepository = commentRepository;
		this.postService = postService;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public List<CommentResponse> findForPost(Long postId, CommentStatus status, AuthUserPrincipal principal) {
		boolean admin = isAdmin(principal);
		if (admin) {
			postService.getPost(postId);
		} else {
			postService.getPublishedPost(postId);
		}
		CommentStatus visibleStatus = admin ? status : CommentStatus.APPROVED;
		return commentRepository.findForPost(postId, visibleStatus).stream()
				.map(this::toResponse)
				.toList();
	}

	public CommentResponse create(Long postId, CommentRequest request, AuthUserPrincipal principal) {
		Post post = postService.getPublishedPost(postId);
		var user = userRepository.findById(principal.id())
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		Comment comment = new Comment();
		comment.setPost(post);
		comment.setUser(user);
		comment.setDisplayName(user.getName());
		comment.setEmail(user.getEmail());
		comment.setBody(request.body());
		comment.setStatus(CommentStatus.PENDING);

		return toResponse(commentRepository.save(comment));
	}

	public CommentResponse approve(Long id) {
		Comment comment = getComment(id);
		comment.setStatus(CommentStatus.APPROVED);
		return toResponse(commentRepository.save(comment));
	}

	public void delete(Long id) {
		commentRepository.delete(getComment(id));
	}

	private Comment getComment(Long id) {
		return commentRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Comment not found"));
	}

	private CommentResponse toResponse(Comment comment) {
		return new CommentResponse(
				comment.getId(),
				comment.getPost().getId(),
				comment.getDisplayName(),
				comment.getEmail(),
				comment.getBody(),
				comment.getStatus(),
				comment.getCreatedAt());
	}

	private boolean isAdmin(AuthUserPrincipal principal) {
		return principal != null && principal.hasRole(UserRole.ADMIN);
	}
}
