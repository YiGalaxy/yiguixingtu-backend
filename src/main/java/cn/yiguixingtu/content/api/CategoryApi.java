package cn.yiguixingtu.content.api;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.content.dto.CategoryDto;
import cn.yiguixingtu.content.dto.CategoryWrite;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;

@RequestMapping
public interface CategoryApi {

    @GetMapping("/api/categories")
    @Operation(operationId = "listPublicCategories", summary = "获取启用的文章分类")
    ApiEnvelope<List<CategoryDto>> listPublicCategories();

    @GetMapping("/api/admin/categories")
    @Operation(operationId = "listAdminCategories", summary = "查询分类")
    ApiEnvelope<List<CategoryDto>> listAdminCategories();

    @PostMapping("/api/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createAdminCategory", summary = "创建分类")
    ApiEnvelope<CategoryDto> create(@Valid @RequestBody CategoryWrite request);

    @PutMapping("/api/admin/categories/{categoryId}")
    @Operation(operationId = "updateAdminCategory", summary = "更新分类")
    ApiEnvelope<CategoryDto> update(@PathVariable long categoryId, @Valid @RequestBody CategoryWrite request);

    @DeleteMapping("/api/admin/categories/{categoryId}")
    @Operation(operationId = "deleteAdminCategory", summary = "删除未被文章引用的分类")
    ApiEnvelope<Void> delete(@PathVariable long categoryId);
}
