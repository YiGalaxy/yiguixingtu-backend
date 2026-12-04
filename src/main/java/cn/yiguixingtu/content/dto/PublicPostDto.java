package cn.yiguixingtu.content.dto;

import cn.yiguixingtu.content.entity.Post;
import java.time.Instant;
import java.util.List;

public record PublicPostDto(String slug, String title, String excerpt, String category,
                            String categorySlug, List<String> tags, String coverUrl,
                            Instant publishedAt, int readMinutes, String authorName) {

    public static PublicPostDto from(Post post, String category, String categorySlug,
                                     List<String> tags, String coverUrl, int readMinutes) {
        return new PublicPostDto(post.getSlug(), post.getTitle(), post.getExcerpt(), category,
                categorySlug, tags, coverUrl, post.getPublishedAt(), readMinutes, post.getAuthorName());
    }
}
