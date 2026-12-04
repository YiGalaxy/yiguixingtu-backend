package cn.yiguixingtu.interaction.api;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.interaction.dto.AdminCommentDto;
import cn.yiguixingtu.interaction.dto.CommentCreate;
import cn.yiguixingtu.interaction.dto.CommentStatusWrite;
import cn.yiguixingtu.interaction.dto.MessageCreate;
import cn.yiguixingtu.interaction.dto.MessageDto;
import cn.yiguixingtu.interaction.dto.MessageUpdate;
import cn.yiguixingtu.interaction.dto.PublicCommentDto;
import cn.yiguixingtu.interaction.dto.SubmissionDto;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;

@RequestMapping
public interface InteractionApi {
    @GetMapping("/api/posts/{slug}/comments")
    @Operation(operationId = "listPublicComments", summary = "获取文章已审核评论")
    ApiEnvelope<PageData<PublicCommentDto>> listPublicComments(@PathVariable String slug,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size);

    @PostMapping("/api/posts/{slug}/comments")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(operationId = "createPublicComment", summary = "提交文章评论")
    ApiEnvelope<SubmissionDto> createComment(@PathVariable String slug, @Valid @RequestBody CommentCreate request,
                                              HttpServletRequest servletRequest);

    @PostMapping("/api/messages")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(operationId = "createPublicMessage", summary = "提交首页留言或联系消息")
    ApiEnvelope<SubmissionDto> createMessage(@Valid @RequestBody MessageCreate request,
                                              HttpServletRequest servletRequest);

    @GetMapping("/api/admin/comments")
    @Operation(operationId = "listAdminComments", summary = "查询评论审核队列")
    ApiEnvelope<PageData<AdminCommentDto>> listAdminComments(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String status);

    @PatchMapping("/api/admin/comments/{commentId}/status")
    @Operation(operationId = "moderateComment", summary = "审核评论")
    ApiEnvelope<Void> moderateComment(@PathVariable long commentId, @Valid @RequestBody CommentStatusWrite request);

    @GetMapping("/api/admin/messages")
    @Operation(operationId = "listAdminMessages", summary = "查询留言和联系消息")
    ApiEnvelope<PageData<MessageDto>> listAdminMessages(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String source,
            @RequestParam(required = false) String status);

    @PatchMapping("/api/admin/messages/{messageId}")
    @Operation(operationId = "updateAdminMessage", summary = "更新消息处理状态和内部备注")
    ApiEnvelope<Void> updateAdminMessage(@PathVariable long messageId, @Valid @RequestBody MessageUpdate request);
}
