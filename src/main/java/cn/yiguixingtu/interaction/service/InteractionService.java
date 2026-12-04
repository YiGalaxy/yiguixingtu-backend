package cn.yiguixingtu.interaction.service;

import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.interaction.dto.AdminCommentDto;
import cn.yiguixingtu.interaction.dto.CommentCreate;
import cn.yiguixingtu.interaction.dto.CommentStatusWrite;
import cn.yiguixingtu.interaction.dto.MessageCreate;
import cn.yiguixingtu.interaction.dto.MessageDto;
import cn.yiguixingtu.interaction.dto.MessageUpdate;
import cn.yiguixingtu.interaction.dto.PublicCommentDto;
import cn.yiguixingtu.interaction.dto.SubmissionDto;

public interface InteractionService {
    PageData<PublicCommentDto> listPublicComments(String slug, int page, int size);
    SubmissionDto createComment(String slug, CommentCreate request, String clientKey);
    SubmissionDto createMessage(MessageCreate request, String clientKey);
    PageData<AdminCommentDto> listAdminComments(int page, int size, String status);
    void moderateComment(long commentId, CommentStatusWrite request);
    PageData<MessageDto> listAdminMessages(int page, int size, String source, String status);
    void updateAdminMessage(long messageId, MessageUpdate request);
}
