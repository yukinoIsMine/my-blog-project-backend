package com.brewnest.blog.controller;

import com.brewnest.blog.dto.ApiResponse;
import com.brewnest.blog.dto.CategoryRequest;
import com.brewnest.blog.dto.CategoryResponse;
import com.brewnest.blog.service.CategoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

	private final CategoryService categoryService;

	public CategoryController(CategoryService categoryService) {
		this.categoryService = categoryService;
	}

	@GetMapping
	public ApiResponse<List<CategoryResponse>> findAll() {
		return new ApiResponse<>(categoryService.findAll());
	}

	@GetMapping("/{id}")
	public ApiResponse<CategoryResponse> findById(@PathVariable Long id) {
		return new ApiResponse<>(categoryService.findById(id));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<CategoryResponse>> create(@Valid @RequestBody CategoryRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED)
				.body(new ApiResponse<>(categoryService.create(request)));
	}

	@PutMapping("/{id}")
	public ApiResponse<CategoryResponse> update(
			@PathVariable Long id,
			@Valid @RequestBody CategoryRequest request) {
		return new ApiResponse<>(categoryService.update(id, request));
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		categoryService.delete(id);
		return ResponseEntity.noContent().build();
	}
}
