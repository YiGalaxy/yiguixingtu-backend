package cn.yiguixingtu.content.dto;

import cn.yiguixingtu.content.entity.Post;
import java.time.Instant;

public record AdminPostSummaryDto(Long id, String slug, String title, String excerpt,
                                 String category, String status, String visibility,
                                 String coverUrl, Instant updatedAt) {

    public static AdminPostSummaryDto from(Post post, String category, String coverUrl) {
        return new AdminPostSummaryDto(post.getId(), post.getSlug(), post.getTitle(), post.getExcerpt(),
                category, post.getStatus(), post.getVisibility(), coverUrl, post.getUpdatedAt());
    }
}
