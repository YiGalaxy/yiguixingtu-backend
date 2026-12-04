package cn.yiguixingtu.site.controller;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.site.api.SiteSettingsApi;
import cn.yiguixingtu.site.service.SiteSettingsService;
import java.util.Map;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SiteSettingsController implements SiteSettingsApi {
    private final SiteSettingsService service;
    public SiteSettingsController(SiteSettingsService service) { this.service = service; }
    @Override public ApiEnvelope<Map<String, Object>> getPublicSite() { return ApiEnvelope.success(service.getPublic()); }
    @Override public ApiEnvelope<Map<String, Object>> getAdminSettings() { return ApiEnvelope.success(service.getAdmin()); }
    @Override public ApiEnvelope<Map<String, Object>> updateSettings(Map<String, Object> request) {
        return ApiEnvelope.success(service.update(request));
    }
}
