package cn.yiguixingtu.interaction.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record MessageUpdate(@Pattern(regexp = "new|in_progress|resolved|spam") String status,
                            @Size(max = 2000) String adminNote) { }
