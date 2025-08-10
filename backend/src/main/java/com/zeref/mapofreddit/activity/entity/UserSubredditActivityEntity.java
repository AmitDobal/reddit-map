package com.zeref.mapofreddit.activity.entity;

import com.zeref.mapofreddit.common.entity.BaseEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.user.entity.UserEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_subreddit_activity")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class UserSubredditActivityEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subreddit_id", nullable = false)
    private SubredditEntity subreddit;

    @Column(name = "comment_count")
    private Integer commentCount = 0;

    @Column(name = "post_count")
    private Integer postCount = 0;

    @Column(name = "total_score")
    private Integer totalScore = 0;

    @Column(name = "first_activity")
    private LocalDateTime firstActivity;

    @Column(name = "last_activity")
    private LocalDateTime lastActivity;

    @PrePersist
    @Override
    protected void onCreate() {
        super.onCreate();
        if (firstActivity == null) {
            firstActivity = LocalDateTime.now();
        }
        if (lastActivity == null) {
            lastActivity = LocalDateTime.now();
        }
    }

    @PreUpdate
    @Override
    protected void onUpdate() {
        lastActivity = LocalDateTime.now();
        super.onUpdate();
    }
}
