package cn.yiguixingtu.interaction.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentCreate(@NotBlank @Size(max = 40) String name,
                            @Email @Size(max = 200) String email,
                            @NotBlank @Size(max = 1200) String body) { }
