package com.zeref.mapofreddit.map.entity;

import com.zeref.mapofreddit.common.entity.BaseEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "subreddit_positions")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class SubredditPositionEntity extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subreddit_id", nullable = false)
    private SubredditEntity subreddit;

    @Column(name = "x_coordinate")
    private Float xCoordinate;

    @Column(name = "y_coordinate")
    private Float yCoordinate;

    @Column(name = "z_coordinate")
    private Float zCoordinate;

    @Column(name = "cluster_id")
    private Integer clusterId;

    @Column(name = "last_updated")
    private LocalDateTime lastUpdated;

    @PrePersist
    @Override
    protected void onCreate() {
        super.onCreate();
        if (lastUpdated == null) {
            lastUpdated = LocalDateTime.now();
        }
    }

    @PreUpdate
    @Override
    protected void onUpdate() {
        lastUpdated = LocalDateTime.now();
        super.onUpdate();
    }
}
