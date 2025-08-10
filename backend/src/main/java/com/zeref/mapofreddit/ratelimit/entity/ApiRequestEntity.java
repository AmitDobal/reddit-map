package com.zeref.mapofreddit.ratelimit.entity;

import com.zeref.mapofreddit.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "api_requests")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class ApiRequestEntity extends BaseEntity {

    @Column(name = "api_name", length = 50)
    private String apiName;

    @Column(name = "endpoint", length = 200)
    private String endpoint;

    @Column(name = "request_count")
    private Integer requestCount = 0;

    @Column(name = "last_request")
    private LocalDateTime lastRequest;

    @Column(name = "rate_limit_reset")
    private LocalDateTime rateLimitReset;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    @Override
    protected void onCreate() {
        super.onCreate();
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (lastRequest == null) {
            lastRequest = LocalDateTime.now();
        }
    }
}
