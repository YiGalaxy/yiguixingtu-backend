package cn.yiguixingtu.site.service;

import cn.yiguixingtu.site.dto.PublicSiteStatsDto;

public interface PublicSiteStatsService {
    PublicSiteStatsDto getStats();
    void recordView();
}
