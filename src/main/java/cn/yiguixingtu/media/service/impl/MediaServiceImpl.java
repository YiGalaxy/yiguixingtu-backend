package cn.yiguixingtu.media.service.impl;

import cn.yiguixingtu.common.web.ApiException;
import cn.yiguixingtu.common.web.PageData;
import cn.yiguixingtu.content.entity.Post;
import cn.yiguixingtu.content.mapper.PostMapper;
import cn.yiguixingtu.media.dto.MediaAssetDto;
import cn.yiguixingtu.media.entity.MediaAsset;
import cn.yiguixingtu.media.mapper.MediaAssetMapper;
import cn.yiguixingtu.media.service.MediaService;
import cn.yiguixingtu.site.entity.SiteSettings;
import cn.yiguixingtu.site.mapper.SiteSettingsMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class MediaServiceImpl implements MediaService {

    private final MediaAssetMapper mediaMapper;
    private final PostMapper postMapper;
    private final SiteSettingsMapper settingsMapper;
    private final ObjectMapper objectMapper;
    private final Path storageDirectory;
    private final long maxBytes;

    public MediaServiceImpl(MediaAssetMapper mediaMapper, PostMapper postMapper,
                            SiteSettingsMapper settingsMapper, ObjectMapper objectMapper,
                            @Value("${media.storage-dir:./data/media}") String storageDirectory,
                            @Value("${media.max-upload-bytes:10485760}") long maxBytes) {
        this.mediaMapper = mediaMapper;
        this.postMapper = postMapper;
        this.settingsMapper = settingsMapper;
        this.objectMapper = objectMapper;
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
        this.maxBytes = maxBytes;
    }

    @Override
    public PageData<MediaAssetDto> list(int page, int size, String query) {
        validatePage(page, size);
        List<MediaAsset> matching = mediaMapper.selectList(Wrappers.<MediaAsset>lambdaQuery()
                .and(StringUtils.hasText(query), wrapper -> wrapper
                        .like(MediaAsset::getFileName, query.trim())
                        .or().like(MediaAsset::getAlt, query.trim()))
                .orderByDesc(MediaAsset::getCreatedAt).orderByDesc(MediaAsset::getId));
        int from = Math.min((page - 1) * size, matching.size());
        int to = Math.min(from + size, matching.size());
        return new PageData<>(matching.subList(from, to).stream().map(MediaAssetDto::from).toList(),
                page, size, matching.size());
    }

    @Override
    public MediaAssetDto upload(MultipartFile file, String alt) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MEDIA_FILE_REQUIRED", "请选择要上传的图片");
        }
        if (file.getSize() > maxBytes) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "MEDIA_TOO_LARGE", "图片不能超过 10 MiB");
        }
        if (alt != null && alt.length() > 300) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MEDIA_ALT_TOO_LONG", "图片替代文本不能超过 300 个字符");
        }
        try {
            byte[] bytes = file.getBytes();
            ImageFormat format = ImageFormat.detect(bytes);
            if (format == null || !format.mimeType.equalsIgnoreCase(file.getContentType())) {
                throw new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_MEDIA_TYPE",
                        "仅支持 PNG、JPEG、GIF 或 WebP 图片，且文件内容类型必须匹配");
            }
            Files.createDirectories(storageDirectory);
            String key = UUID.randomUUID() + "." + format.extension;
            Path target = resolveStorageKey(key);
            Path temporary = Files.createTempFile(storageDirectory, ".upload-", ".tmp");
            try {
                Files.write(temporary, bytes);
                // Nginx serves this public media volume as a different, read-only user.
                if (Files.getFileAttributeView(temporary, PosixFileAttributeView.class) != null) {
                    Files.setPosixFilePermissions(temporary, PosixFilePermissions.fromString("rw-r--r--"));
                }
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temporary);
            }
            MediaAsset media = new MediaAsset();
            media.setStorageKey(key);
            media.setFileName(safeFileName(file.getOriginalFilename(), format.extension));
            media.setMimeType(format.mimeType);
            media.setSizeBytes((long) bytes.length);
            media.setAlt(alt == null ? "" : alt.trim());
            if (!format.equals(ImageFormat.WEBP)) {
                var image = ImageIO.read(new java.io.ByteArrayInputStream(bytes));
                if (image == null) {
                    Files.deleteIfExists(target);
                    throw new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "INVALID_IMAGE", "上传文件不是有效图片");
                }
                media.setWidth(image.getWidth());
                media.setHeight(image.getHeight());
            }
            media.setCreatedAt(Instant.now());
            try {
                mediaMapper.insert(media);
            } catch (RuntimeException exception) {
                Files.deleteIfExists(target);
                throw exception;
            }
            return MediaAssetDto.from(media);
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "MEDIA_STORAGE_FAILED", "图片保存失败");
        }
    }

    @Override
    @Transactional
    public void delete(long mediaId) {
        MediaAsset media = mediaMapper.selectById(mediaId);
        if (media == null) throw new ApiException(HttpStatus.NOT_FOUND, "MEDIA_NOT_FOUND", "媒体文件不存在");
        if (postMapper.selectCount(Wrappers.<Post>lambdaQuery().eq(Post::getCoverMediaId, mediaId)) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "MEDIA_IN_USE", "仍有文章使用该图片，不能删除");
        }
        if (hasActiveSiteSettingsReference(mediaId)) {
            throw new ApiException(HttpStatus.CONFLICT, "MEDIA_IN_USE", "站点配置仍在使用该图片，不能删除");
        }
        removeInactiveSiteSettingsReferences(mediaId);
        try {
            mediaMapper.deleteById(mediaId);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "MEDIA_IN_USE", "仍有内容使用该图片，不能删除");
        }
        try {
            Files.deleteIfExists(resolveStorageKey(media.getStorageKey()));
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "MEDIA_DELETE_FAILED", "图片文件删除失败");
        }
    }

    private Map<String, Object> readSiteSettings() {
        SiteSettings settings = settingsMapper.selectById(1);
        if (settings == null || !StringUtils.hasText(settings.getPayload())) return new java.util.LinkedHashMap<>();
        try {
            return objectMapper.readValue(settings.getPayload(), new TypeReference<>() { });
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SITE_SETTINGS_INVALID", "站点配置无法读取");
        }
    }

    private boolean hasActiveSiteSettingsReference(long mediaId) {
        Object gallery = readSiteSettings().get("gallery");
        if (!(gallery instanceof List<?> list)) return false;
        return list.stream().filter(Map.class::isInstance).map(item -> (Map<?, ?>) item)
                .filter(item -> Boolean.TRUE.equals(item.get("enabled")))
                .map(item -> item.get("mediaId")).filter(Number.class::isInstance)
                .map(Number.class::cast).anyMatch(id -> id.longValue() == mediaId);
    }

    private void removeInactiveSiteSettingsReferences(long mediaId) {
        SiteSettings settings = settingsMapper.selectById(1);
        if (settings == null || !StringUtils.hasText(settings.getPayload())) return;
        Map<String, Object> config = readSiteSettings();
        Object galleryValue = config.get("gallery");
        if (!(galleryValue instanceof List<?> gallery)) return;
        List<Object> retained = new ArrayList<>();
        boolean changed = false;
        for (Object item : gallery) {
            if (item instanceof Map<?, ?> fields && !Boolean.TRUE.equals(fields.get("enabled"))
                    && fields.get("mediaId") instanceof Number id && id.longValue() == mediaId) {
                changed = true;
            } else {
                retained.add(item);
            }
        }
        if (!changed) return;
        config.put("gallery", retained);
        try {
            settings.setPayload(objectMapper.writeValueAsString(config));
            settings.setUpdatedAt(Instant.now());
            settingsMapper.updateById(settings);
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SITE_SETTINGS_SAVE_FAILED", "清理停用的图库图片失败");
        }
    }

    private Path resolveStorageKey(String key) {
        Path resolved = storageDirectory.resolve(key).normalize();
        if (!resolved.startsWith(storageDirectory)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_STORAGE_KEY", "媒体存储路径不合法");
        }
        return resolved;
    }

    private void validatePage(int page, int size) {
        if (page < 1 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAGE", "分页参数必须满足 page ≥ 1 且 1 ≤ size ≤ 100");
        }
    }

    private String safeFileName(String originalName, String extension) {
        String basename = originalName == null ? "image" : originalName.replace('\\', '/');
        basename = basename.substring(basename.lastIndexOf('/') + 1).replaceAll("[^\\p{L}\\p{N}._-]", "_");
        if (!StringUtils.hasText(basename)) basename = "image." + extension;
        return basename.length() > 255 ? basename.substring(basename.length() - 255) : basename;
    }

    private record ImageFormat(String extension, String mimeType, byte[] signature) {
        static final ImageFormat PNG = new ImageFormat("png", "image/png", new byte[]{(byte) 0x89, 0x50, 0x4e, 0x47});
        static final ImageFormat JPEG = new ImageFormat("jpg", "image/jpeg", new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff});
        static final ImageFormat GIF = new ImageFormat("gif", "image/gif", new byte[]{0x47, 0x49, 0x46, 0x38});
        static final ImageFormat WEBP = new ImageFormat("webp", "image/webp", new byte[]{0x52, 0x49, 0x46, 0x46});

        static ImageFormat detect(byte[] bytes) {
            if (matches(bytes, PNG.signature)) return PNG;
            if (matches(bytes, JPEG.signature)) return JPEG;
            if (matches(bytes, GIF.signature)) return GIF;
            if (matches(bytes, WEBP.signature) && bytes.length >= 12 && bytes[8] == 'W' && bytes[9] == 'E'
                    && bytes[10] == 'B' && bytes[11] == 'P') return WEBP;
            return null;
        }

        private static boolean matches(byte[] data, byte[] prefix) {
            if (data.length < prefix.length) return false;
            for (int index = 0; index < prefix.length; index++) if (data[index] != prefix[index]) return false;
            return true;
        }
    }
}
