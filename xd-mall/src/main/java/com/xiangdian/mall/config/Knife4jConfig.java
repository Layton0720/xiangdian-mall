package com.xiangdian.mall.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j（springdoc-openapi）接口文档配置
 * 文档地址：http://localhost:8080/api/v1/doc.html
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI xdMallOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("“饷店”电商系统 API 文档")
                .description("软件体系结构 实验八、实验九：Spring Boot + MyBatis-Plus 后端接口")
                .version("1.0.0"));
    }
}
