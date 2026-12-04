package cn.yiguixingtu.interaction.dto;

import cn.yiguixingtu.interaction.entity.PostComment;
import java.time.Instant;

public record AdminCommentDto(Long id, String postSlug, String name, String body, Instant createdAt,
                              String email, String postTitle, String status) {
    public static AdminCommentDto from(PostComment comment, String slug, String title) {
        return new AdminCommentDto(comment.getId(), slug, comment.getAuthorName(), comment.getBody(),
                comment.getCreatedAt(), comment.getEmail(), title, comment.getStatus());
    }
}
