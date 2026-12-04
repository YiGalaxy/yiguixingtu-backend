package cn.yiguixingtu.content.service;

import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.content.dto.AdminPostDto;
import cn.yiguixingtu.content.dto.AdminPostSummaryDto;
import cn.yiguixingtu.content.dto.PostDetailDto;
import cn.yiguixingtu.content.dto.PostStatusWrite;
import cn.yiguixingtu.content.dto.PostWrite;
import cn.yiguixingtu.content.dto.PublicPostDto;

public interface PostService {

    PageData<PublicPostDto> listPublic(int page, int size, String category, String query,
                                       String duration, String sort, Boolean featured);

    PostDetailDto getPublic(String slug);

    PageData<AdminPostSummaryDto> listAdmin(int page, int size, String status, String query, Long categoryId);

    AdminPostDto create(PostWrite request);

    AdminPostDto getAdmin(long postId);

    AdminPostDto update(long postId, PostWrite request);

    void delete(long postId);

    AdminPostDto updateStatus(long postId, PostStatusWrite request);
}
