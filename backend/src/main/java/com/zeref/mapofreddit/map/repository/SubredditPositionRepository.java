package com.zeref.mapofreddit.map.repository;

import com.zeref.mapofreddit.map.entity.SubredditPositionEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SubredditPositionRepository extends JpaRepository<SubredditPositionEntity, Long> {

    Optional<SubredditPositionEntity> findBySubreddit(SubredditEntity subreddit);

    @Query("SELECT sp FROM SubredditPositionEntity sp WHERE sp.subreddit.name = :subredditName")
    Optional<SubredditPositionEntity> findBySubredditName(@Param("subredditName") String subredditName);

    @Query("SELECT sp FROM SubredditPositionEntity sp WHERE sp.clusterId = :clusterId")
    List<SubredditPositionEntity> findByClusterId(@Param("clusterId") Integer clusterId);

    @Query("SELECT sp FROM SubredditPositionEntity sp WHERE sp.lastUpdated >= :since")
    List<SubredditPositionEntity> findRecentlyUpdated(@Param("since") LocalDateTime since);
}
