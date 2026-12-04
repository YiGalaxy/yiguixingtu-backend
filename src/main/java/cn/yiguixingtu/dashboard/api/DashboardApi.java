package cn.yiguixingtu.dashboard.api;

import cn.yiguixingtu.common.web.ApiEnvelope;
import cn.yiguixingtu.dashboard.dto.DashboardDto;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping
public interface DashboardApi {
    @GetMapping("/api/admin/dashboard")
    @Operation(operationId = "getAdminDashboard", summary = "获取后台仪表盘统计")
    ApiEnvelope<DashboardDto> getDashboard();
}
