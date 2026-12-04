package cn.yiguixingtu.content.dto;

import cn.yiguixingtu.content.entity.Tag;

public record TagDto(Long id, String name, String slug) {

    public static TagDto from(Tag tag) {
        return new TagDto(tag.getId(), tag.getName(), tag.getSlug());
    }
}
