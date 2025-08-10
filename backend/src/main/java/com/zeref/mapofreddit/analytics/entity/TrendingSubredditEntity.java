package com.zeref.mapofreddit.analytics.entity;

import com.zeref.mapofreddit.common.entity.BaseEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "trending_subreddits")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class TrendingSubredditEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subreddit_id", nullable = false)
    private SubredditEntity subreddit;

    @Column(name = "trend_score")
    private Float trendScore;

    @Column(name = "growth_percentage")
    private Float growthPercentage;

    @Column(name = "period_start")
    private LocalDateTime periodStart;

    @Column(name = "period_end")
    private LocalDateTime periodEnd;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    @Override
    protected void onCreate() {
        super.onCreate();
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
