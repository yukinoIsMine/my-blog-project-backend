package com.brewnest.blog.repository;

import com.brewnest.blog.entity.Comment;
import com.brewnest.blog.model.CommentStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CommentRepository extends JpaRepository<Comment, Long> {

	@Query("""
			select c from Comment c
			join fetch c.post p
			where p.id = :postId
				and (:status is null or c.status = :status)
			order by c.createdAt desc
			""")
	List<Comment> findForPost(
			@Param("postId") Long postId,
			@Param("status") CommentStatus status);
}
