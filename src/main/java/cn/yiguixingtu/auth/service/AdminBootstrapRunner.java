package cn.yiguixingtu.auth.service;

import cn.yiguixingtu.auth.entity.AdminUser;
import cn.yiguixingtu.auth.mapper.AdminUserMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final Environment environment;
    private final AdminUserMapper mapper;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapRunner(Environment environment, AdminUserMapper mapper, PasswordEncoder passwordEncoder) {
        this.environment = environment;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        String username = environment.getProperty("ADMIN_BOOTSTRAP_USERNAME", "").trim();
        String password = environment.getProperty("ADMIN_BOOTSTRAP_PASSWORD", "");
        String displayName = environment.getProperty("ADMIN_BOOTSTRAP_DISPLAY_NAME", "站点管理员").trim();
        if (username.isEmpty() && password.isEmpty()) {
            LOGGER.warn("未提供初始管理员凭据；请通过一次性环境变量 ADMIN_BOOTSTRAP_USERNAME / ADMIN_BOOTSTRAP_PASSWORD 初始化首个管理员。");
            return;
        }
        if (username.isEmpty() || password.isBlank()) {
            throw new IllegalStateException("初始管理员用户名和密码必须同时提供，且密码不能为空。");
        }
        if (password.length() > 72) {
            throw new IllegalStateException("初始管理员密码不能超过 72 个字符。");
        }
        Long adminCount = mapper.selectCount(Wrappers.<AdminUser>lambdaQuery());
        if (adminCount != null && adminCount > 0) {
            LOGGER.info("数据库已存在管理员账户，跳过一次性管理员初始化。");
            return;
        }

        Instant now = Instant.now();
        AdminUser admin = new AdminUser();
        admin.setUsername(username);
        admin.setDisplayName(displayName.isEmpty() ? "站点管理员" : displayName);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole("ADMIN");
        admin.setEnabled(true);
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        mapper.insert(admin);
        LOGGER.info("已通过受控初始化配置创建首个管理员账户。请移除初始化凭据后重启服务。");
    }
}
