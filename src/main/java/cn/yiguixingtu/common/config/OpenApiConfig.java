package cn.yiguixingtu.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI yiguixingtuOpenApi() {
        return new OpenAPI().info(new Info()
                .title("亿轨星途 API")
                .version("0.1.0")
                .description("后台业务接口以经审核的 OpenAPI 契约为准。"));
    }
}
