package com.zeref.mapofreddit.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Map of Reddit API")
                        .description("Interactive map of Reddit communities with similarity analysis and clustering")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Map of Reddit Team")
                                .email("support@mapofreddit.com")
                                .url("https://mapofreddit.com"))
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8081")
                                .description("Development server"),
                        new Server()
                                .url("https://api.mapofreddit.com")
                                .description("Production server")));
    }
}
