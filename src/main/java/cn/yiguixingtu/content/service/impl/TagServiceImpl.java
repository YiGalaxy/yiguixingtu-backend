package cn.yiguixingtu.content.service.impl;

import cn.yiguixingtu.common.web.ApiException;
import cn.yiguixingtu.content.dto.TagDto;
import cn.yiguixingtu.content.dto.TagWrite;
import cn.yiguixingtu.content.entity.Tag;
import cn.yiguixingtu.content.mapper.TagMapper;
import cn.yiguixingtu.content.service.TagService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TagServiceImpl implements TagService {

    private final TagMapper mapper;

    public TagServiceImpl(TagMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<TagDto> list() {
        return mapper.selectList(Wrappers.<Tag>lambdaQuery().orderByAsc(Tag::getSortOrder).orderByAsc(Tag::getId))
                .stream().map(TagDto::from).toList();
    }

    @Override
    @Transactional
    public TagDto create(TagWrite request) {
        String slug = normalizeSlug(request.slug());
        ensureSlugAvailable(slug, null);
        Instant now = Instant.now();
        Tag tag = new Tag();
        tag.setName(request.name().trim());
        tag.setSlug(slug);
        applyMetadata(tag, request);
        tag.setCreatedAt(now);
        tag.setUpdatedAt(now);
        mapper.insert(tag);
        return TagDto.from(tag);
    }

    @Override
    @Transactional
    public TagDto update(long tagId, TagWrite request) {
        Tag tag = requireTag(tagId);
        String slug = normalizeSlug(request.slug());
        ensureSlugAvailable(slug, tagId);
        tag.setName(request.name().trim());
        tag.setSlug(slug);
        applyMetadata(tag, request);
        tag.setUpdatedAt(Instant.now());
        mapper.updateById(tag);
        return TagDto.from(tag);
    }

    @Override
    @Transactional
    public void delete(long tagId) {
        requireTag(tagId);
        try {
            mapper.deleteById(tagId);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "TAG_IN_USE", "仍有文章使用该标签，不能删除");
        }
    }

    private Tag requireTag(long tagId) {
        Tag tag = mapper.selectById(tagId);
        if (tag == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "TAG_NOT_FOUND", "标签不存在");
        }
        return tag;
    }

    private void ensureSlugAvailable(String slug, Long excludedId) {
        long count = mapper.selectCount(Wrappers.<Tag>lambdaQuery()
                .eq(Tag::getSlug, slug)
                .ne(excludedId != null, Tag::getId, excludedId));
        if (count > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "TAG_SLUG_EXISTS", "标签 slug 已被使用");
        }
    }

    private String normalizeSlug(String slug) {
        String normalized = slug.trim();
        if (!normalized.matches("[a-zA-Z0-9]+(?:[-_][a-zA-Z0-9]+)*")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SLUG", "slug 只能包含字母、数字、短横线或下划线");
        }
        return normalized.toLowerCase(java.util.Locale.ROOT);
    }

    private void applyMetadata(Tag tag, TagWrite request) {
        tag.setDescription(request.description() == null ? "" : request.description().trim());
        tag.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        tag.setEnabled(request.enabled() == null || request.enabled());
    }

}
