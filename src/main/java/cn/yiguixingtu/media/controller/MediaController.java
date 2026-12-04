package cn.yiguixingtu.media.controller;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.media.api.MediaApi;
import cn.yiguixingtu.media.dto.MediaAssetDto;
import cn.yiguixingtu.media.service.MediaService;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class MediaController implements MediaApi {

    private final MediaService service;

    public MediaController(MediaService service) {
        this.service = service;
    }

    @Override
    public ApiEnvelope<PageData<MediaAssetDto>> list(int page, int size, String q) {
        return ApiEnvelope.success(service.list(page, size, q));
    }

    @Override
    public ApiEnvelope<MediaAssetDto> upload(MultipartFile file, String alt) {
        return ApiEnvelope.success(service.upload(file, alt));
    }

    @Override
    public ApiEnvelope<Void> delete(long mediaId) {
        service.delete(mediaId);
        return ApiEnvelope.ok();
    }
}
