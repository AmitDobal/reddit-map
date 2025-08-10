package com.zeref.mapofreddit.clustering.entity;

import com.zeref.mapofreddit.common.entity.BaseEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "subreddit_similarities")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class SubredditSimilarityEntity extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subreddit_a_id", nullable = false)
    private SubredditEntity subredditA;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subreddit_b_id", nullable = false)
    private SubredditEntity subredditB;

    @Column(name = "jaccard_similarity")
    private Float jaccardSimilarity;

    @Column(name = "cosine_similarity")
    private Float cosineSimilarity;

    @Column(name = "shared_users")
    private Integer sharedUsers;

    @Column(name = "total_users")
    private Integer totalUsers;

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
