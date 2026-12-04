package cn.yiguixingtu.content.service;

import cn.yiguixingtu.content.dto.CategoryDto;
import cn.yiguixingtu.content.dto.CategoryWrite;
import java.util.List;

public interface CategoryService {

    List<CategoryDto> listPublic();

    List<CategoryDto> listAdmin();

    CategoryDto create(CategoryWrite request);

    CategoryDto update(long categoryId, CategoryWrite request);

    void delete(long categoryId);
}
