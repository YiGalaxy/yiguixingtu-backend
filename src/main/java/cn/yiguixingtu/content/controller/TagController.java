package cn.yiguixingtu.content.controller;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.content.api.TagApi;
import cn.yiguixingtu.content.dto.TagDto;
import cn.yiguixingtu.content.dto.TagWrite;
import cn.yiguixingtu.content.service.TagService;
import java.util.List;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TagController implements TagApi {

    private final TagService service;

    public TagController(TagService service) {
        this.service = service;
    }

    @Override
    public ApiEnvelope<List<TagDto>> list() {
        return ApiEnvelope.success(service.list());
    }

    @Override
    public ApiEnvelope<TagDto> create(TagWrite request) {
        return ApiEnvelope.success(service.create(request));
    }

    @Override
    public ApiEnvelope<TagDto> update(long tagId, TagWrite request) {
        return ApiEnvelope.success(service.update(tagId, request));
    }

    @Override
    public ApiEnvelope<Void> delete(long tagId) {
        service.delete(tagId);
        return ApiEnvelope.ok();
    }
}
