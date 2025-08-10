package com.zeref.mapofreddit.clustering.entity;

import com.zeref.mapofreddit.common.entity.BaseEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

@Entity
@Table(name = "subreddit_clusters")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class SubredditClusterEntity extends BaseEntity {

    @Column(name = "cluster_id")
    private Integer clusterId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subreddit_id", nullable = false)
    private SubredditEntity subreddit;

    @Column(name = "cluster_name", length = 200)
    private String clusterName;

    @Column(name = "cluster_description", columnDefinition = "TEXT")
    private String clusterDescription;

    @Column(name = "confidence_score")
    private Float confidenceScore;
}
