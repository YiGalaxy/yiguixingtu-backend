package cn.yiguixingtu.auth.service;

import cn.yiguixingtu.auth.entity.AdminUser;
import cn.yiguixingtu.auth.mapper.AdminUserMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

public class AdminUserDetailsService implements UserDetailsService {

    private final AdminUserMapper mapper;

    public AdminUserDetailsService(AdminUserMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AdminUser admin = mapper.selectOne(Wrappers.<AdminUser>lambdaQuery()
                .eq(AdminUser::getUsername, username));
        if (admin == null) {
            throw new UsernameNotFoundException("Administrator was not found");
        }
        return User.withUsername(admin.getUsername())
                .password(admin.getPasswordHash())
                .authorities("ROLE_" + admin.getRole())
                .disabled(!admin.isEnabled())
                .build();
    }
}
