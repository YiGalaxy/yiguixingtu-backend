package cn.yiguixingtu.site.controller;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.site.api.PublicSiteStatsApi;
import cn.yiguixingtu.site.dto.PublicSiteStatsDto;
import cn.yiguixingtu.site.service.PublicSiteStatsService;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PublicSiteStatsController implements PublicSiteStatsApi {
    private final PublicSiteStatsService service;

    public PublicSiteStatsController(PublicSiteStatsService service) {
        this.service = service;
    }

    @Override
    public ApiEnvelope<PublicSiteStatsDto> getStats() {
        return ApiEnvelope.success(service.getStats());
    }

    @Override
    public ApiEnvelope<Void> recordView() {
        service.recordView();
        return ApiEnvelope.ok();
    }
}
