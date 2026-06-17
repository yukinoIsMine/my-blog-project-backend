package com.brewnest.blog.service;

import com.brewnest.blog.dto.CategoryRequest;
import com.brewnest.blog.dto.CategoryResponse;
import com.brewnest.blog.entity.Category;
import com.brewnest.blog.exception.BadRequestException;
import com.brewnest.blog.exception.DuplicateResourceException;
import com.brewnest.blog.exception.ResourceNotFoundException;
import com.brewnest.blog.repository.CategoryRepository;
import com.brewnest.blog.repository.PostRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryService {

	private final CategoryRepository categoryRepository;
	private final PostRepository postRepository;

	public CategoryService(CategoryRepository categoryRepository, PostRepository postRepository) {
		this.categoryRepository = categoryRepository;
		this.postRepository = postRepository;
	}

	@Transactional(readOnly = true)
	public List<CategoryResponse> findAll() {
		return categoryRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public CategoryResponse findById(Long id) {
		return toResponse(getCategory(id));
	}

	public CategoryResponse create(CategoryRequest request) {
		if (categoryRepository.existsBySlug(request.slug())) {
			throw new DuplicateResourceException("Category slug already exists");
		}

		Category category = new Category();
		applyRequest(category, request);
		return toResponse(categoryRepository.save(category));
	}

	public CategoryResponse update(Long id, CategoryRequest request) {
		Category category = getCategory(id);
		if (categoryRepository.existsBySlugAndIdNot(request.slug(), id)) {
			throw new DuplicateResourceException("Category slug already exists");
		}

		applyRequest(category, request);
		return toResponse(categoryRepository.save(category));
	}

	public void delete(Long id) {
		Category category = getCategory(id);
		if (postRepository.existsByCategoryId(id)) {
			throw new BadRequestException("Cannot delete category while posts are assigned to it");
		}
		categoryRepository.delete(category);
	}

	@Transactional(readOnly = true)
	public Category getCategory(Long id) {
		return categoryRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Category not found"));
	}

	private void applyRequest(Category category, CategoryRequest request) {
		category.setName(request.name());
		category.setSlug(request.slug());
		category.setDescription(request.description());
	}

	public CategoryResponse toResponse(Category category) {
		if (category == null) {
			return null;
		}
		return new CategoryResponse(
				category.getId(),
				category.getName(),
				category.getSlug(),
				category.getDescription(),
				category.getCreatedAt(),
				category.getUpdatedAt());
	}
}
