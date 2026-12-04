package cn.yiguixingtu.content.api;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.content.dto.TagDto;
import cn.yiguixingtu.content.dto.TagWrite;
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
public interface TagApi {

    @GetMapping("/api/admin/tags")
    @Operation(operationId = "listAdminTags", summary = "查询标签")
    ApiEnvelope<List<TagDto>> list();

    @PostMapping("/api/admin/tags")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createAdminTag", summary = "创建标签")
    ApiEnvelope<TagDto> create(@Valid @RequestBody TagWrite request);

    @PutMapping("/api/admin/tags/{tagId}")
    @Operation(operationId = "updateAdminTag", summary = "更新标签")
    ApiEnvelope<TagDto> update(@PathVariable long tagId, @Valid @RequestBody TagWrite request);

    @DeleteMapping("/api/admin/tags/{tagId}")
    @Operation(operationId = "deleteAdminTag", summary = "删除标签")
    ApiEnvelope<Void> delete(@PathVariable long tagId);
}
