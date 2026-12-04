package cn.yiguixingtu.common.config;

import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.session.MapSessionRepository;
import org.springframework.session.Session;

@Configuration(proxyBeanMethods = false)
@Profile("local")
public class LocalSessionConfig {

    @Bean
    MapSessionRepository localSessionRepository() {
        return new MapSessionRepository(new ConcurrentHashMap<String, Session>());
    }
}
