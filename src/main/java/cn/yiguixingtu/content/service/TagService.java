package cn.yiguixingtu.content.service;

import cn.yiguixingtu.content.dto.TagDto;
import cn.yiguixingtu.content.dto.TagWrite;
import java.util.List;

public interface TagService {

    List<TagDto> list();

    TagDto create(TagWrite request);

    TagDto update(long tagId, TagWrite request);

    void delete(long tagId);
}
