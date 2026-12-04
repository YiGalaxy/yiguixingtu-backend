package cn.yiguixingtu.media.dto;

import cn.yiguixingtu.media.entity.MediaAsset;
import java.time.Instant;

public record MediaAssetDto(Long id, String url, String fileName, String mimeType, Long sizeBytes,
                            Integer width, Integer height, String alt, Instant createdAt) {

    public static MediaAssetDto from(MediaAsset media) {
        return new MediaAssetDto(media.getId(), "/media/" + media.getStorageKey(), media.getFileName(),
                media.getMimeType(), media.getSizeBytes(), media.getWidth(), media.getHeight(),
                media.getAlt(), media.getCreatedAt());
    }
}
