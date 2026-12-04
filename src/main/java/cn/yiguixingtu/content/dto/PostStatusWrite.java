package cn.yiguixingtu.content.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record PostStatusWrite(@NotBlank String status, Instant publishedAt) {
}
