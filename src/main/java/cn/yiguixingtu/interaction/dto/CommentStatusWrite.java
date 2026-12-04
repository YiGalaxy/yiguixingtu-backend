package cn.yiguixingtu.interaction.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;

public record CommentStatusWrite(@NotBlank @Pattern(regexp = "approved|rejected|spam") String status) { }
