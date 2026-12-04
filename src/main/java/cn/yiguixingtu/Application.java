package cn.yiguixingtu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.mybatis.spring.annotation.MapperScan;

@SpringBootApplication
@MapperScan({"cn.yiguixingtu.auth.mapper", "cn.yiguixingtu.content.mapper", "cn.yiguixingtu.media.mapper",
        "cn.yiguixingtu.interaction.mapper", "cn.yiguixingtu.site.mapper"})
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
