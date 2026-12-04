package cn.yiguixingtu.site.service.impl;

import cn.yiguixingtu.common.web.ApiException;
import cn.yiguixingtu.content.entity.Post;
import cn.yiguixingtu.content.mapper.PostMapper;
import cn.yiguixingtu.media.mapper.MediaAssetMapper;
import cn.yiguixingtu.media.entity.MediaAsset;
import cn.yiguixingtu.site.entity.SiteSettings;
import cn.yiguixingtu.site.mapper.SiteSettingsMapper;
import cn.yiguixingtu.site.service.SiteSettingsService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class SiteSettingsServiceImpl implements SiteSettingsService {
    private final SiteSettingsMapper mapper;
    private final MediaAssetMapper mediaMapper;
    private final PostMapper postMapper;
    private final ObjectMapper objectMapper;

    public SiteSettingsServiceImpl(SiteSettingsMapper mapper, MediaAssetMapper mediaMapper,
                                   PostMapper postMapper, ObjectMapper objectMapper) {
        this.mapper = mapper;
        this.mediaMapper = mediaMapper;
        this.postMapper = postMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public Map<String, Object> getAdmin() {
        Map<String, Object> config = read();
        addMediaUrls(config.get("gallery"), "mediaId");
        config.remove("heroCharacters");
        return config;
    }

    @Override
    public Map<String, Object> getPublic() {
        Map<String, Object> config = read();
        config.remove("heroCharacters");
        for (String key : List.of("socialLinks", "footerLinks", "gallery")) {
            Object value = config.get(key);
            if (value instanceof List<?> list) {
                config.put(key, list.stream().filter(Map.class::isInstance)
                        .map(item -> (Map<?, ?>) item).filter(item -> Boolean.TRUE.equals(item.get("enabled")))
                        .toList());
            }
        }
        addMediaUrls(config.get("gallery"), "mediaId");
        Object featured = config.get("featuredPostSlugs");
        if (featured instanceof List<?> slugs) {
            Set<String> published = postMapper.selectList(Wrappers.<Post>lambdaQuery()
                            .eq(Post::getStatus, "published").eq(Post::getVisibility, "public")
                            .le(Post::getPublishedAt, Instant.now()).in(!slugs.isEmpty(), Post::getSlug, slugs))
                    .stream().map(Post::getSlug).collect(java.util.stream.Collectors.toSet());
            config.put("featuredPostSlugs", slugs.stream().filter(String.class::isInstance).map(String.class::cast)
                    .filter(published::contains).distinct().toList());
        }
        return config;
    }

    private void addMediaUrls(Object value, String idKey) {
        if (!(value instanceof List<?> list)) return;
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> raw)) continue;
            Object id = raw.get(idKey);
            if (!(id instanceof Number number)) continue;
            MediaAsset media = mediaMapper.selectById(number.longValue());
            if (media != null) {
                @SuppressWarnings("unchecked")
                Map<String, Object> fields = (Map<String, Object>) raw;
                fields.put("url", "/media/" + media.getStorageKey());
            }
        }
    }

    @Override
    @Transactional
    public Map<String, Object> update(Map<String, Object> request) {
        if (request == null) throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SITE_SETTINGS", "站点配置不能为空");
        Map<String, Object> payload = new LinkedHashMap<>(request);
        payload.remove("heroCharacters");
        validateMediaReferences(payload, "gallery", "mediaId");
        validateList(payload, "socialLinks", Set.of("qq", "wechat", "bilibili", "x", "github", "facebook", "email", "other"));
        validateList(payload, "gallery", null);
        validateList(payload, "footerLinks", null);
        try {
            SiteSettings settings = mapper.selectById(1);
            settings.setPayload(objectMapper.writeValueAsString(payload));
            settings.setUpdatedAt(Instant.now());
            mapper.updateById(settings);
            return read();
        } catch (Exception exception) {
            if (exception instanceof ApiException apiException) throw apiException;
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SITE_SETTINGS_SAVE_FAILED", "站点配置保存失败");
        }
    }

    private Map<String, Object> read() {
        SiteSettings settings = mapper.selectById(1);
        if (settings == null || settings.getPayload() == null || settings.getPayload().isBlank()) return new LinkedHashMap<>();
        try {
            return objectMapper.readValue(settings.getPayload(), new TypeReference<>() { });
        } catch (Exception exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "SITE_SETTINGS_INVALID", "站点配置无法读取");
        }
    }

    private void validateMediaReferences(Map<String, Object> request, String key, String idKey) {
        Object value = request.get(key);
        if (!(value instanceof List<?> list)) return;
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> fields)) continue;
            Object id = fields.get(idKey);
            if (id instanceof Number number && mediaMapper.selectById(number.longValue()) == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "MEDIA_NOT_FOUND", "站点配置引用的媒体不存在");
            }
        }
    }

    private void validateList(Map<String, Object> request, String key, Set<String> allowedPlatforms) {
        Object value = request.get(key);
        if (value == null) return;
        if (!(value instanceof List<?> list)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SITE_SETTINGS", key + " 必须为数组");
        }
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> fields)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SITE_SETTINGS", key + " 配置项不合法");
            }
            Object platform = fields.get("platform");
            if (allowedPlatforms != null && platform != null && !allowedPlatforms.contains(platform)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SITE_SETTINGS", "社交平台类型不合法");
            }
        }
    }
}
