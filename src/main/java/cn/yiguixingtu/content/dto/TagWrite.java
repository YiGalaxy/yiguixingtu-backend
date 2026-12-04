package cn.yiguixingtu.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TagWrite(@NotBlank @Size(max = 80) String name,
                       @NotBlank @Size(max = 100) String slug) {
}
