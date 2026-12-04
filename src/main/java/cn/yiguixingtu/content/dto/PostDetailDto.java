package cn.yiguixingtu.content.dto;

import cn.yiguixingtu.content.entity.Post;
import java.util.List;

public record PostDetailDto(String slug, String title, String excerpt, String category,
                            String categorySlug, List<String> tags, String coverUrl,
                            java.time.Instant publishedAt, int readMinutes, String authorName,
                            String bodyMarkdown, String quote, String seoTitle, String seoDescription) {

    public static PostDetailDto from(Post post, String category, String categorySlug,
                                     List<String> tags, String coverUrl, int readMinutes) {
        return new PostDetailDto(post.getSlug(), post.getTitle(), post.getExcerpt(), category,
                categorySlug, tags, coverUrl, post.getPublishedAt(), readMinutes, post.getAuthorName(),
                post.getBodyMarkdown(), post.getQuote(), post.getSeoTitle(), post.getSeoDescription());
    }
}
