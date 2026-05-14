package com.rxbuddy.catalog.category;

import com.rxbuddy.catalog.category.dto.CategoryRequest;
import com.rxbuddy.catalog.category.dto.CategoryResponse;
import com.rxbuddy.common.exception.BadRequestException;
import com.rxbuddy.common.exception.DuplicateResourceException;
import com.rxbuddy.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public List<CategoryResponse> getAll(Long tenantId) {
        return categoryRepository.findByTenantIdAndDeletedAtIsNullOrderByNameAsc(tenantId).stream()
                .map(CategoryResponse::fromEntity)
                .toList();
    }

    public List<CategoryResponse> getRootCategories(Long tenantId) {
        return categoryRepository.findByTenantIdAndParentIsNullAndDeletedAtIsNullOrderByNameAsc(tenantId).stream()
                .map(CategoryResponse::fromEntity)
                .toList();
    }

    public CategoryResponse getById(Long id, Long tenantId) {
        Category category = categoryRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));
        return CategoryResponse.fromEntity(category);
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request, Long tenantId) {
        Category parent = null;
        if (request.getParentId() != null) {
            parent = categoryRepository.findByIdAndTenantIdAndDeletedAtIsNull(request.getParentId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent Category", "id", request.getParentId()));
        }

        if (categoryRepository.existsByTenantIdAndNameAndParentAndDeletedAtIsNull(tenantId, request.getName(), parent)) {
            throw new DuplicateResourceException("name", request.getName());
        }

        Category category = Category.builder()
                .name(request.getName())
                .description(request.getDescription())
                .parent(parent)
                .isActive(true)
                .build();
        category.setTenantId(tenantId);

        category = categoryRepository.save(category);
        return CategoryResponse.fromEntity(category);
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request, Long tenantId) {
        Category category = categoryRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));

        Category parent = null;
        if (request.getParentId() != null) {
            if (request.getParentId().equals(id)) {
                throw new BadRequestException("Category cannot be its own parent");
            }
            parent = categoryRepository.findByIdAndTenantIdAndDeletedAtIsNull(request.getParentId(), tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Parent Category", "id", request.getParentId()));
        }

        category.setName(request.getName());
        category.setDescription(request.getDescription());
        category.setParent(parent);

        category = categoryRepository.save(category);
        return CategoryResponse.fromEntity(category);
    }

    @Transactional
    public void delete(Long id, Long tenantId, Long userId) {
        Category category = categoryRepository.findByIdAndTenantIdAndDeletedAtIsNull(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Category", "id", id));
        category.softDelete(userId);
        categoryRepository.save(category);
    }
}
