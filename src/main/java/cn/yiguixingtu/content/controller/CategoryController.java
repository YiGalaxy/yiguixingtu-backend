package cn.yiguixingtu.content.controller;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.content.api.CategoryApi;
import cn.yiguixingtu.content.dto.CategoryDto;
import cn.yiguixingtu.content.dto.CategoryWrite;
import cn.yiguixingtu.content.service.CategoryService;
import java.util.List;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CategoryController implements CategoryApi {

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    @Override
    public ApiEnvelope<List<CategoryDto>> listPublicCategories() {
        return ApiEnvelope.success(service.listPublic());
    }

    @Override
    public ApiEnvelope<List<CategoryDto>> listAdminCategories() {
        return ApiEnvelope.success(service.listAdmin());
    }

    @Override
    public ApiEnvelope<CategoryDto> create(CategoryWrite request) {
        return ApiEnvelope.success(service.create(request));
    }

    @Override
    public ApiEnvelope<CategoryDto> update(long categoryId, CategoryWrite request) {
        return ApiEnvelope.success(service.update(categoryId, request));
    }

    @Override
    public ApiEnvelope<Void> delete(long categoryId) {
        service.delete(categoryId);
        return ApiEnvelope.ok();
    }
}
