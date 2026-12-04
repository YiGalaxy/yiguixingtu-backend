package cn.yiguixingtu.auth.controller;

import cn.yiguixingtu.auth.dto.AdminUserDto;
import cn.yiguixingtu.auth.dto.CsrfTokenDto;
import cn.yiguixingtu.auth.dto.LoginRequest;
import cn.yiguixingtu.auth.api.AdminAuthApi;
import cn.yiguixingtu.auth.entity.AdminUser;
import cn.yiguixingtu.auth.mapper.AdminUserMapper;
import cn.yiguixingtu.common.web.ApiEnvelope;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AdminAuthController implements AdminAuthApi {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final AdminUserMapper adminUserMapper;

    public AdminAuthController(AuthenticationManager authenticationManager,
                               SecurityContextRepository securityContextRepository,
                               AdminUserMapper adminUserMapper) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.adminUserMapper = adminUserMapper;
    }

    @Override
    public ApiEnvelope<CsrfTokenDto> csrf(CsrfToken csrfToken) {
        return ApiEnvelope.success(new CsrfTokenDto("X-XSRF-TOKEN", csrfToken.getToken()));
    }

    @Override
    public ApiEnvelope<AdminUserDto> login(LoginRequest request,
                                           HttpServletRequest servletRequest,
                                           HttpServletResponse servletResponse) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(request.username(), request.password()));
        if (servletRequest.getSession(false) != null) {
            servletRequest.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, servletRequest, servletResponse);

        AdminUser admin = adminUserMapper.selectOne(
                com.baomidou.mybatisplus.core.toolkit.Wrappers.<AdminUser>lambdaQuery()
                        .eq(AdminUser::getUsername, authentication.getName()));
        return ApiEnvelope.success(toDto(admin));
    }

    @Override
    public ApiEnvelope<Void> logout(Authentication authentication, HttpServletRequest request,
                                    HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return ApiEnvelope.ok();
    }

    @Override
    public ApiEnvelope<AdminUserDto> current(Authentication authentication) {
        AdminUser admin = adminUserMapper.selectOne(
                com.baomidou.mybatisplus.core.toolkit.Wrappers.<AdminUser>lambdaQuery()
                        .eq(AdminUser::getUsername, authentication.getName()));
        return ApiEnvelope.success(toDto(admin));
    }

    private AdminUserDto toDto(AdminUser admin) {
        return new AdminUserDto(admin.getId(), admin.getUsername(), admin.getDisplayName(), admin.getRole());
    }
}
