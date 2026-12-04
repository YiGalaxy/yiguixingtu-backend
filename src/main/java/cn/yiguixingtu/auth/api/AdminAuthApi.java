package cn.yiguixingtu.auth.api;

import io.swagger.v3.oas.annotations.Operation;
import cn.yiguixingtu.auth.dto.AdminUserDto;
import cn.yiguixingtu.auth.dto.CsrfTokenDto;
import cn.yiguixingtu.auth.dto.LoginRequest;
import cn.yiguixingtu.common.web.ApiEnvelope;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/api/admin/auth")
public interface AdminAuthApi {

    @GetMapping("/csrf")
    @Operation(operationId = "getCsrfToken", summary = "初始化 CSRF 防护令牌")
    ApiEnvelope<CsrfTokenDto> csrf(CsrfToken csrfToken);

    @PostMapping("/login")
    @Operation(operationId = "adminLogin", summary = "管理员登录并创建会话")
    ApiEnvelope<AdminUserDto> login(@Valid @RequestBody LoginRequest request,
                                    HttpServletRequest servletRequest,
                                    HttpServletResponse servletResponse);

    @PostMapping("/logout")
    @Operation(operationId = "adminLogout", summary = "注销管理员会话")
    ApiEnvelope<Void> logout(Authentication authentication, HttpServletRequest request,
                             HttpServletResponse response);

    @GetMapping("/me")
    @Operation(operationId = "getCurrentAdmin", summary = "获取当前管理员")
    ApiEnvelope<AdminUserDto> current(Authentication authentication);
}
