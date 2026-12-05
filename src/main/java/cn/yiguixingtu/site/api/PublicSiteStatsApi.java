package cn.yiguixingtu.site.api;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.site.dto.PublicSiteStatsDto;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/site/stats")
public interface PublicSiteStatsApi {
    @GetMapping
    @Operation(operationId = "getPublicSiteStats", summary = "获取公开站点统计")
    ApiEnvelope<PublicSiteStatsDto> getStats();

    @PostMapping("/views")
    @Operation(operationId = "recordPublicSiteView", summary = "记录一次公开页面访问")
    ApiEnvelope<Void> recordView();
}
