package com.zeref.mapofreddit.subreddit.entity;

import com.zeref.mapofreddit.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "subreddits")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class SubredditEntity extends BaseEntity {

    @Column(name = "name", length = 100, unique = true, nullable = false)
    private String name;

    @Column(name = "display_name", length = 100)
    private String displayName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "subscribers")
    private Integer subscribers;

    @Column(name = "active_users")
    private Integer activeUsers;

    @Column(name = "created_utc")
    private LocalDateTime createdUtc;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @PreUpdate
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
        super.onUpdate();
    }
}
