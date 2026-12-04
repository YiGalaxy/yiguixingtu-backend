package cn.yiguixingtu.interaction.service.impl;

import cn.yiguixingtu.common.web.ApiException;
import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.content.entity.Post;
import cn.yiguixingtu.content.mapper.PostMapper;
import cn.yiguixingtu.interaction.dto.AdminCommentDto;
import cn.yiguixingtu.interaction.dto.CommentCreate;
import cn.yiguixingtu.interaction.dto.CommentStatusWrite;
import cn.yiguixingtu.interaction.dto.MessageCreate;
import cn.yiguixingtu.interaction.dto.MessageDto;
import cn.yiguixingtu.interaction.dto.MessageUpdate;
import cn.yiguixingtu.interaction.dto.PublicCommentDto;
import cn.yiguixingtu.interaction.dto.SubmissionDto;
import cn.yiguixingtu.interaction.entity.PostComment;
import cn.yiguixingtu.interaction.entity.VisitorMessage;
import cn.yiguixingtu.interaction.mapper.PostCommentMapper;
import cn.yiguixingtu.interaction.mapper.VisitorMessageMapper;
import cn.yiguixingtu.interaction.service.InteractionService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class InteractionServiceImpl implements InteractionService {
    private static final int RATE_LIMIT = 5;
    private static final long RATE_WINDOW_MILLIS = 60_000L;
    private final PostCommentMapper commentMapper;
    private final VisitorMessageMapper messageMapper;
    private final PostMapper postMapper;
    private final Map<String, Window> rateWindows = new ConcurrentHashMap<>();

    public InteractionServiceImpl(PostCommentMapper commentMapper, VisitorMessageMapper messageMapper,
                                  PostMapper postMapper) {
        this.commentMapper = commentMapper;
        this.messageMapper = messageMapper;
        this.postMapper = postMapper;
    }

    @Override
    public PageData<PublicCommentDto> listPublicComments(String slug, int page, int size) {
        validatePage(page, size);
        Post post = requirePublicPost(slug);
        List<PostComment> comments = commentMapper.selectList(Wrappers.<PostComment>lambdaQuery()
                .eq(PostComment::getPostId, post.getId()).eq(PostComment::getStatus, "approved")
                .orderByDesc(PostComment::getCreatedAt).orderByDesc(PostComment::getId));
        return page(comments, page, size, comment -> PublicCommentDto.from(comment, slug));
    }

    @Override
    @Transactional
    public SubmissionDto createComment(String slug, CommentCreate request, String clientKey) {
        Post post = requirePublicPost(slug);
        enforceRateLimit("comment:" + clientKey);
        PostComment comment = new PostComment();
        comment.setPostId(post.getId());
        comment.setAuthorName(request.name().trim());
        comment.setEmail(trimToNull(request.email()));
        comment.setBody(request.body().trim());
        comment.setStatus("pending");
        comment.setCreatedAt(Instant.now());
        comment.setUpdatedAt(comment.getCreatedAt());
        commentMapper.insert(comment);
        return new SubmissionDto(comment.getId(), "pending", "评论已提交，审核通过后显示");
    }

    @Override
    @Transactional
    public SubmissionDto createMessage(MessageCreate request, String clientKey) {
        enforceRateLimit("message:" + clientKey);
        VisitorMessage message = new VisitorMessage();
        message.setSource(request.source());
        message.setName(request.name().trim());
        message.setEmail(trimToNull(request.email()));
        message.setSubject(request.subject().trim());
        message.setBody(request.body().trim());
        message.setStatus("new");
        message.setCreatedAt(Instant.now());
        message.setUpdatedAt(message.getCreatedAt());
        messageMapper.insert(message);
        return new SubmissionDto(message.getId(), "new", "消息已收到");
    }

    @Override
    public PageData<AdminCommentDto> listAdminComments(int page, int size, String status) {
        validatePage(page, size);
        validateEnum(status, Set.of("pending", "approved", "rejected", "spam"), "status");
        List<PostComment> comments = commentMapper.selectList(Wrappers.<PostComment>lambdaQuery()
                .eq(StringUtils.hasText(status), PostComment::getStatus, status)
                .orderByDesc(PostComment::getCreatedAt).orderByDesc(PostComment::getId));
        List<AdminCommentDto> items = comments.stream().skip((long) (page - 1) * size).limit(size).map(comment -> {
            Post post = postMapper.selectById(comment.getPostId());
            return AdminCommentDto.from(comment, post == null ? "" : post.getSlug(), post == null ? "" : post.getTitle());
        }).toList();
        return new PageData<>(items, page, size, comments.size());
    }

    @Override
    @Transactional
    public void moderateComment(long commentId, CommentStatusWrite request) {
        PostComment comment = commentMapper.selectById(commentId);
        if (comment == null) throw new ApiException(HttpStatus.NOT_FOUND, "COMMENT_NOT_FOUND", "评论不存在");
        validateEnum(request.status(), Set.of("approved", "rejected", "spam"), "status");
        comment.setStatus(request.status());
        comment.setUpdatedAt(Instant.now());
        commentMapper.updateById(comment);
    }

    @Override
    public PageData<MessageDto> listAdminMessages(int page, int size, String source, String status) {
        validatePage(page, size);
        validateEnum(source, Set.of("guestbook", "contact"), "source");
        validateEnum(status, Set.of("new", "in_progress", "resolved", "spam"), "status");
        List<VisitorMessage> messages = messageMapper.selectList(Wrappers.<VisitorMessage>lambdaQuery()
                .eq(StringUtils.hasText(source), VisitorMessage::getSource, source)
                .eq(StringUtils.hasText(status), VisitorMessage::getStatus, status)
                .orderByDesc(VisitorMessage::getCreatedAt).orderByDesc(VisitorMessage::getId));
        return page(messages, page, size, MessageDto::from);
    }

    @Override
    @Transactional
    public void updateAdminMessage(long messageId, MessageUpdate request) {
        if (request.status() == null && request.adminNote() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_UPDATE", "至少提供一个要更新的字段");
        }
        VisitorMessage message = messageMapper.selectById(messageId);
        if (message == null) throw new ApiException(HttpStatus.NOT_FOUND, "MESSAGE_NOT_FOUND", "消息不存在");
        if (request.status() != null) {
            validateEnum(request.status(), Set.of("new", "in_progress", "resolved", "spam"), "status");
            message.setStatus(request.status());
        }
        if (request.adminNote() != null) message.setAdminNote(request.adminNote().trim());
        message.setUpdatedAt(Instant.now());
        messageMapper.updateById(message);
    }

    private Post requirePublicPost(String slug) {
        Post post = postMapper.selectOne(Wrappers.<Post>lambdaQuery().eq(Post::getSlug, slug)
                .eq(Post::getStatus, "published").eq(Post::getVisibility, "public")
                .le(Post::getPublishedAt, Instant.now()));
        if (post == null) throw new ApiException(HttpStatus.NOT_FOUND, "POST_NOT_FOUND", "文章不存在");
        return post;
    }

    private <T, R> PageData<R> page(List<T> values, int page, int size,
                                    java.util.function.Function<T, R> mapper) {
        long offset = (long) (page - 1) * size;
        List<R> items = values.stream().skip(offset).limit(size).map(mapper).toList();
        return new PageData<>(items, page, size, values.size());
    }

    private void enforceRateLimit(String key) {
        long now = System.currentTimeMillis();
        Window window = rateWindows.compute(key, (ignored, previous) -> previous == null
                || now - previous.startMillis >= RATE_WINDOW_MILLIS ? new Window(now, 1)
                : new Window(previous.startMillis, previous.count + 1));
        if (window.count > RATE_LIMIT) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED", "提交过于频繁，请稍后再试");
        }
    }

    private void validatePage(int page, int size) {
        if (page < 1 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "分页参数必须满足 page ≥ 1 且 1 ≤ size ≤ 100");
        }
    }

    private void validateEnum(String value, Set<String> allowed, String field) {
        if (value != null && !value.isBlank() && !allowed.contains(value)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_" + field.toUpperCase(), "参数不合法");
        }
    }

    private String trimToNull(String value) { return StringUtils.hasText(value) ? value.trim() : null; }
    private record Window(long startMillis, int count) { }
}
