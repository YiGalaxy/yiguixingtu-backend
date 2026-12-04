package cn.yiguixingtu.content.dto;

import cn.yiguixingtu.content.entity.Category;

public record CategoryDto(Long id, String name, String slug, String description,
                          Integer sortOrder, Boolean enabled) {

    public static CategoryDto from(Category category) {
        return new CategoryDto(category.getId(), category.getName(), category.getSlug(),
                category.getDescription(), category.getSortOrder(), category.getEnabled());
    }
}
