package cn.yiguixingtu.content.dto;

import cn.yiguixingtu.content.entity.Post;
import java.time.Instant;
import java.util.List;

public record AdminPostDto(Long id, String slug, String title, String excerpt, String category,
                           String categorySlug, List<String> tags, String coverUrl,
                           Instant publishedAt, int readMinutes, String authorName,
                           String bodyMarkdown, String quote, String seoTitle, String seoDescription,
                           String status, String visibility, Integer featuredOrder, Instant updatedAt,
                           Long categoryId, List<Long> tagIds, Long coverMediaId) {

    public static AdminPostDto from(Post post, String category, String categorySlug, List<String> tags,
                                    List<Long> tagIds, String coverUrl, int readMinutes) {
        return new AdminPostDto(post.getId(), post.getSlug(), post.getTitle(), post.getExcerpt(), category,
                categorySlug, tags, coverUrl, post.getPublishedAt(), readMinutes, post.getAuthorName(),
                post.getBodyMarkdown(), post.getQuote(), post.getSeoTitle(), post.getSeoDescription(),
                post.getStatus(), post.getVisibility(), post.getFeaturedOrder(), post.getUpdatedAt(),
                post.getCategoryId(), tagIds, post.getCoverMediaId());
    }
}
