package com.zeref.mapofreddit.analytics.entity;

import com.zeref.mapofreddit.common.entity.BaseEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "subreddit_stats")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class SubredditStatsEntity extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subreddit_id", nullable = false)
    private SubredditEntity subreddit;

    @Column(name = "total_posts")
    private Integer totalPosts = 0;

    @Column(name = "total_comments")
    private Integer totalComments = 0;

    @Column(name = "unique_users")
    private Integer uniqueUsers = 0;

    @Column(name = "avg_score")
    private Float avgScore = 0.0f;

    @Column(name = "growth_rate")
    private Float growthRate = 0.0f;

    @Column(name = "engagement_rate")
    private Float engagementRate = 0.0f;

    @Column(name = "last_calculated")
    private LocalDateTime lastCalculated;

    @PrePersist
    @Override
    protected void onCreate() {
        super.onCreate();
        if (lastCalculated == null) {
            lastCalculated = LocalDateTime.now();
        }
    }

    @PreUpdate
    @Override
    protected void onUpdate() {
        lastCalculated = LocalDateTime.now();
        super.onUpdate();
    }
}
