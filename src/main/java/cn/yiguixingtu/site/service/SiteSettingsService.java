package cn.yiguixingtu.site.service;

import java.util.Map;

public interface SiteSettingsService {
    Map<String, Object> getPublic();
    Map<String, Object> getAdmin();
    Map<String, Object> update(Map<String, Object> request);
}
