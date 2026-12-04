package cn.yiguixingtu.interaction.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MessageCreate(@NotBlank @Pattern(regexp = "guestbook|contact") String source,
                            @NotBlank @Size(max = 60) String name,
                            @Email @Size(max = 200) String email,
                            @NotBlank @Size(max = 120) String subject,
                            @NotBlank @Size(max = 2000) String body) { }
