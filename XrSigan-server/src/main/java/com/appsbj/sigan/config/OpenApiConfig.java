package com.appsbj.sigan.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI (Swagger) 配置类
 * 用于生成和配置 API 文档
 * 
 * @author XrSigan
 * @version 1.0.0
 */
@Configuration
public class OpenApiConfig {

    /**
     * 配置 OpenAPI 文档信息
     * 
     * @return OpenAPI 配置对象
     */
    @Bean
    public OpenAPI customOpenAPI(AppVersion appVersion) {
        return new OpenAPI()
                .info(new Info()
                        .title("XrSigan API 文档")
                        .version(appVersion.buildVersion())
                        .description("XrSigan REST API 文档\n\n" +
                                "本系统提供用户权限管理、工作流审批、系统管理等基础功能。\n\n" +
                                "## 认证说明\n" +
                                "系统使用 JWT。先调用 `/api/v1/auth/login` 获取 Token，再在请求头携带 `Authorization: Bearer <token>`。\n\n" +
                                "## 统一响应格式\n" +
                                "所有 API 接口使用统一的响应格式 `ApiResponse<T>`：\n" +
                                "- `success`: 操作是否成功（boolean）\n" +
                                "- `message`: 响应消息（string）\n" +
                                "- `data`: 响应数据（泛型，可选）\n" +
                                "- `errorCode`: 错误代码（string，可选）\n\n" +
                                "## 权限说明\n" +
                                "系统基于资源的权限控制，每个接口需要相应的权限才能访问。\n" +
                                "权限格式：`资源.操作`，例如：`user.read`, `user.create`, `user.update`, `user.delete`")
                        .contact(new Contact()
                                .name("XrSigan")
                                .email("support@example.com"))
                        .license(new License()
                                .name("Apache-2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8088")
                                .description("本地开发环境"),
                        new Server()
                                .url("https://api.example.com")
                                .description("生产环境")));
    }
}

