package cn.yiguixingtu.media.service;

import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.media.dto.MediaAssetDto;
import org.springframework.web.multipart.MultipartFile;

public interface MediaService {

    PageData<MediaAssetDto> list(int page, int size, String query);

    MediaAssetDto upload(MultipartFile file, String alt);

    void delete(long mediaId);
}
