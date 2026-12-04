package cn.yiguixingtu.site.api;

import cn.yiguixingtu.common.web.ApiEnvelope;
import io.swagger.v3.oas.annotations.Operation;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping
public interface SiteSettingsApi {
    @GetMapping("/api/site")
    @Operation(operationId = "getPublicSite", summary = "获取公开站点配置")
    ApiEnvelope<Map<String, Object>> getPublicSite();

    @GetMapping("/api/admin/site-settings")
    @Operation(operationId = "getAdminSiteSettings", summary = "获取后台站点配置")
    ApiEnvelope<Map<String, Object>> getAdminSettings();

    @PutMapping("/api/admin/site-settings")
    @Operation(operationId = "updateAdminSiteSettings", summary = "更新站点配置")
    ApiEnvelope<Map<String, Object>> updateSettings(@RequestBody Map<String, Object> request);
}
