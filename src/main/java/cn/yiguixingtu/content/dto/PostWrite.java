package cn.yiguixingtu.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public record PostWrite(
        @NotBlank @Size(max = 240) String title,
        @Size(max = 180) String slug,
        @Size(max = 600) String excerpt,
        @NotNull String bodyMarkdown,
        @Size(max = 500) String quote,
        Long coverMediaId,
        Long categoryId,
        List<Long> tagIds,
        @NotBlank String status,
        @NotBlank String visibility,
        Instant publishedAt,
        Integer featuredOrder,
        @Size(max = 240) String seoTitle,
        @Size(max = 500) String seoDescription) {
}
