package com.brewnest.blog.repository;

import com.brewnest.blog.entity.Post;
import com.brewnest.blog.model.PostStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, Long> {

	Optional<Post> findBySlug(String slug);

	boolean existsBySlug(String slug);

	boolean existsBySlugAndIdNot(String slug, Long id);

	boolean existsByCategoryId(Long categoryId);

	@Query("""
			select p from Post p
			left join fetch p.category c
			where (:status is null or p.status = :status)
				and (:categorySlug is null or c.slug = :categorySlug)
				and (
					:search is null
					or lower(p.title) like lower(concat('%', :search, '%'))
					or lower(p.summary) like lower(concat('%', :search, '%'))
					or lower(p.content) like lower(concat('%', :search, '%'))
				)
			order by p.createdAt desc
			""")
	List<Post> search(
			@Param("status") PostStatus status,
			@Param("categorySlug") String categorySlug,
			@Param("search") String search);
}
