package cn.yiguixingtu.interaction.dto;

import cn.yiguixingtu.interaction.entity.VisitorMessage;
import java.time.Instant;

public record MessageDto(Long id, String source, String name, String email, String subject, String body,
                         String status, String adminNote, Instant createdAt) {
    public static MessageDto from(VisitorMessage message) {
        return new MessageDto(message.getId(), message.getSource(), message.getName(), message.getEmail(),
                message.getSubject(), message.getBody(), message.getStatus(), message.getAdminNote(), message.getCreatedAt());
    }
}
