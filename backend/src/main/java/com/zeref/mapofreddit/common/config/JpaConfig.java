package com.zeref.mapofreddit.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@Configuration
@EnableJpaAuditing
@EnableJpaRepositories(basePackages = "com.zeref.mapofreddit")
public class JpaConfig {
    // JPA configuration is handled by Spring Boot auto-configuration
    // This class enables JPA auditing for @CreatedDate and @LastModifiedDate
}
