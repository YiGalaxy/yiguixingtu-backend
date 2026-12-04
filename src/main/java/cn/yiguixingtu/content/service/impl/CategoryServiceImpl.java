package cn.yiguixingtu.content.service.impl;

import cn.yiguixingtu.common.web.ApiException;
import cn.yiguixingtu.content.dto.CategoryDto;
import cn.yiguixingtu.content.dto.CategoryWrite;
import cn.yiguixingtu.content.entity.Category;
import cn.yiguixingtu.content.mapper.CategoryMapper;
import cn.yiguixingtu.content.service.CategoryService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.Instant;
import java.util.List;
import java.util.function.Consumer;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper mapper;

    public CategoryServiceImpl(CategoryMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<CategoryDto> listPublic() {
        return mapper.selectList(Wrappers.<Category>lambdaQuery()
                        .eq(Category::getEnabled, true)
                        .orderByAsc(Category::getSortOrder)
                        .orderByAsc(Category::getId))
                .stream().map(CategoryDto::from).toList();
    }

    @Override
    public List<CategoryDto> listAdmin() {
        return mapper.selectList(Wrappers.<Category>lambdaQuery()
                        .orderByAsc(Category::getSortOrder)
                        .orderByAsc(Category::getId))
                .stream().map(CategoryDto::from).toList();
    }

    @Override
    @Transactional
    public CategoryDto create(CategoryWrite request) {
        String slug = normalizeSlug(request.slug());
        ensureSlugAvailable(slug, null);
        Instant now = Instant.now();
        Category category = new Category();
        apply(category, request, slug);
        category.setCreatedAt(now);
        category.setUpdatedAt(now);
        mapper.insert(category);
        return CategoryDto.from(category);
    }

    @Override
    @Transactional
    public CategoryDto update(long categoryId, CategoryWrite request) {
        Category category = requireCategory(categoryId);
        String slug = normalizeSlug(request.slug());
        ensureSlugAvailable(slug, categoryId);
        apply(category, request, slug);
        category.setUpdatedAt(Instant.now());
        mapper.updateById(category);
        return CategoryDto.from(category);
    }

    @Override
    @Transactional
    public void delete(long categoryId) {
        requireCategory(categoryId);
        try {
            mapper.deleteById(categoryId);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_IN_USE", "仍有文章使用该分类，不能删除");
        }
    }

    private Category requireCategory(long categoryId) {
        Category category = mapper.selectById(categoryId);
        if (category == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "分类不存在");
        }
        return category;
    }

    private void ensureSlugAvailable(String slug, Long excludedId) {
        long count = mapper.selectCount(Wrappers.<Category>lambdaQuery()
                .eq(Category::getSlug, slug)
                .ne(excludedId != null, Category::getId, excludedId));
        if (count > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "CATEGORY_SLUG_EXISTS", "分类 slug 已被使用");
        }
    }

    private void apply(Category category, CategoryWrite request, String slug) {
        category.setName(request.name().trim());
        category.setSlug(slug);
        category.setDescription(trimToNull(request.description()));
        category.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        category.setEnabled(request.enabled() == null || request.enabled());
    }

    private String normalizeSlug(String slug) {
        String normalized = slug.trim();
        if (!normalized.matches("[a-zA-Z0-9]+(?:[-_][a-zA-Z0-9]+)*")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SLUG", "slug 只能包含字母、数字、短横线或下划线");
        }
        return normalized.toLowerCase(java.util.Locale.ROOT);
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
