package cn.yiguixingtu.interaction.dto;

import cn.yiguixingtu.interaction.entity.PostComment;
import java.time.Instant;

public record PublicCommentDto(Long id, String postSlug, String name, String body, Instant createdAt) {
    public static PublicCommentDto from(PostComment comment, String slug) {
        return new PublicCommentDto(comment.getId(), slug, comment.getAuthorName(), comment.getBody(), comment.getCreatedAt());
    }
}
