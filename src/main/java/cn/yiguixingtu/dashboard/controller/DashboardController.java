package cn.yiguixingtu.dashboard.controller;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.dashboard.api.DashboardApi;
import cn.yiguixingtu.dashboard.dto.DashboardDto;
import cn.yiguixingtu.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController implements DashboardApi {
    private final DashboardService service;
    public DashboardController(DashboardService service) { this.service = service; }
    @Override public ApiEnvelope<DashboardDto> getDashboard() { return ApiEnvelope.success(service.getDashboard()); }
}
