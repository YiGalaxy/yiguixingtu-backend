package cn.yiguixingtu.media.api;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.media.dto.MediaAssetDto;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MultipartFile;

@RequestMapping
public interface MediaApi {

    @GetMapping("/api/admin/media")
    @Operation(operationId = "listAdminMedia", summary = "查询媒体库")
    ApiEnvelope<PageData<MediaAssetDto>> list(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) String q);

    @PostMapping(value = "/api/admin/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "uploadAdminMedia", summary = "上传媒体文件")
    ApiEnvelope<MediaAssetDto> upload(@RequestParam("file") MultipartFile file,
                                      @RequestParam(defaultValue = "") String alt);

    @DeleteMapping("/api/admin/media/{mediaId}")
    @Operation(operationId = "deleteAdminMedia", summary = "删除未被内容引用的媒体")
    ApiEnvelope<Void> delete(@PathVariable long mediaId);
}
