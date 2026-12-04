package cn.yiguixingtu.content.controller;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.content.api.PostApi;
import cn.yiguixingtu.content.dto.AdminPostDto;
import cn.yiguixingtu.content.dto.AdminPostSummaryDto;
import cn.yiguixingtu.content.dto.PostDetailDto;
import cn.yiguixingtu.content.dto.PostStatusWrite;
import cn.yiguixingtu.content.dto.PostWrite;
import cn.yiguixingtu.content.dto.PublicPostDto;
import cn.yiguixingtu.content.service.PostService;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PostController implements PostApi {

    private final PostService service;

    public PostController(PostService service) {
        this.service = service;
    }

    @Override
    public ApiEnvelope<PageData<PublicPostDto>> listPublic(int page, int size, String category, String q,
                                                           String duration, String sort, Boolean featured) {
        return ApiEnvelope.success(service.listPublic(page, size, category, q, duration, sort, featured));
    }

    @Override
    public ApiEnvelope<PostDetailDto> getPublic(String slug) {
        return ApiEnvelope.success(service.getPublic(slug));
    }

    @Override
    public ApiEnvelope<PageData<AdminPostSummaryDto>> listAdmin(int page, int size, String status, String q,
                                                                Long categoryId) {
        return ApiEnvelope.success(service.listAdmin(page, size, status, q, categoryId));
    }

    @Override
    public ApiEnvelope<AdminPostDto> create(PostWrite request) {
        return ApiEnvelope.success(service.create(request));
    }

    @Override
    public ApiEnvelope<AdminPostDto> getAdmin(long postId) {
        return ApiEnvelope.success(service.getAdmin(postId));
    }

    @Override
    public ApiEnvelope<AdminPostDto> update(long postId, PostWrite request) {
        return ApiEnvelope.success(service.update(postId, request));
    }

    @Override
    public ApiEnvelope<Void> delete(long postId) {
        service.delete(postId);
        return ApiEnvelope.ok();
    }

    @Override
    public ApiEnvelope<AdminPostDto> updateStatus(long postId, PostStatusWrite request) {
        return ApiEnvelope.success(service.updateStatus(postId, request));
    }
}
