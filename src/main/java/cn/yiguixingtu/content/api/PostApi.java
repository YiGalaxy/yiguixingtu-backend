package cn.yiguixingtu.content.api;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.content.dto.AdminPostDto;
import cn.yiguixingtu.content.dto.AdminPostSummaryDto;
import cn.yiguixingtu.content.dto.PostDetailDto;
import cn.yiguixingtu.content.dto.PostStatusWrite;
import cn.yiguixingtu.content.dto.PostWrite;
import cn.yiguixingtu.content.dto.PublicPostDto;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.http.HttpStatus;

@RequestMapping
public interface PostApi {

    @GetMapping("/api/posts")
    @Operation(operationId = "listPublicPosts", summary = "分页查询已发布文章")
    ApiEnvelope<PageData<PublicPostDto>> listPublic(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "all") String duration,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(required = false) Boolean featured);

    @GetMapping("/api/posts/{slug}")
    @Operation(operationId = "getPublicPost", summary = "获取已发布文章详情")
    ApiEnvelope<PostDetailDto> getPublic(@PathVariable String slug);

    @GetMapping("/api/admin/posts")
    @Operation(operationId = "listAdminPosts", summary = "分页查询后台文章")
    ApiEnvelope<PageData<AdminPostSummaryDto>> listAdmin(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId);

    @PostMapping("/api/admin/posts")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createAdminPost", summary = "创建文章")
    ApiEnvelope<AdminPostDto> create(@Valid @RequestBody PostWrite request);

    @GetMapping("/api/admin/posts/{postId}")
    @Operation(operationId = "getAdminPost", summary = "获取后台文章编辑数据")
    ApiEnvelope<AdminPostDto> getAdmin(@PathVariable long postId);

    @PutMapping("/api/admin/posts/{postId}")
    @Operation(operationId = "updateAdminPost", summary = "更新文章")
    ApiEnvelope<AdminPostDto> update(@PathVariable long postId, @Valid @RequestBody PostWrite request);

    @DeleteMapping("/api/admin/posts/{postId}")
    @Operation(operationId = "deleteAdminPost", summary = "删除文章")
    ApiEnvelope<Void> delete(@PathVariable long postId);

    @PatchMapping("/api/admin/posts/{postId}/status")
    @Operation(operationId = "updateAdminPostStatus", summary = "发布、撤回或归档文章")
    ApiEnvelope<AdminPostDto> updateStatus(@PathVariable long postId, @Valid @RequestBody PostStatusWrite request);
}
