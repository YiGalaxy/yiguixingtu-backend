package cn.yiguixingtu.interaction.controller;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.interaction.api.InteractionApi;
import cn.yiguixingtu.interaction.dto.AdminCommentDto;
import cn.yiguixingtu.interaction.dto.CommentCreate;
import cn.yiguixingtu.interaction.dto.CommentStatusWrite;
import cn.yiguixingtu.interaction.dto.MessageCreate;
import cn.yiguixingtu.interaction.dto.MessageDto;
import cn.yiguixingtu.interaction.dto.MessageUpdate;
import cn.yiguixingtu.interaction.dto.PublicCommentDto;
import cn.yiguixingtu.interaction.dto.SubmissionDto;
import cn.yiguixingtu.interaction.service.InteractionService;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class InteractionController implements InteractionApi {
    private final InteractionService service;
    public InteractionController(InteractionService service) { this.service = service; }

    @Override
    public ApiEnvelope<PageData<PublicCommentDto>> listPublicComments(String slug, int page, int size) {
        return ApiEnvelope.success(service.listPublicComments(slug, page, size));
    }
    @Override
    public ApiEnvelope<SubmissionDto> createComment(String slug, CommentCreate request,
                                                    jakarta.servlet.http.HttpServletRequest servletRequest) {
        return ApiEnvelope.success(service.createComment(slug, request, clientAddress(servletRequest)));
    }
    @Override
    public ApiEnvelope<SubmissionDto> createMessage(MessageCreate request,
                                                    jakarta.servlet.http.HttpServletRequest servletRequest) {
        return ApiEnvelope.success(service.createMessage(request, clientAddress(servletRequest)));
    }
    @Override
    public ApiEnvelope<PageData<AdminCommentDto>> listAdminComments(int page, int size, String status) {
        return ApiEnvelope.success(service.listAdminComments(page, size, status));
    }
    @Override
    public ApiEnvelope<Void> moderateComment(long commentId, CommentStatusWrite request) {
        service.moderateComment(commentId, request);
        return ApiEnvelope.ok();
    }
    @Override
    public ApiEnvelope<PageData<MessageDto>> listAdminMessages(int page, int size, String source, String status) {
        return ApiEnvelope.success(service.listAdminMessages(page, size, source, status));
    }
    @Override
    public ApiEnvelope<Void> updateAdminMessage(long messageId, MessageUpdate request) {
        service.updateAdminMessage(messageId, request);
        return ApiEnvelope.ok();
    }

    private String clientAddress(jakarta.servlet.http.HttpServletRequest request) {
        String proxyAddress = request.getHeader("X-Real-IP");
        return proxyAddress == null || proxyAddress.isBlank() ? request.getRemoteAddr() : proxyAddress;
    }
}
