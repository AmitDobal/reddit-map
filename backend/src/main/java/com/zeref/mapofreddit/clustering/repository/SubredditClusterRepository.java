package com.zeref.mapofreddit.clustering.repository;

import com.zeref.mapofreddit.clustering.entity.SubredditClusterEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubredditClusterRepository extends JpaRepository<SubredditClusterEntity, Long> {

    Optional<SubredditClusterEntity> findBySubreddit(SubredditEntity subreddit);

    List<SubredditClusterEntity> findByClusterId(Integer clusterId);

    @Query("SELECT sc FROM SubredditClusterEntity sc WHERE sc.subreddit.name = :subredditName")
    Optional<SubredditClusterEntity> findBySubredditName(@Param("subredditName") String subredditName);

    @Query("SELECT sc FROM SubredditClusterEntity sc WHERE sc.clusterId = :clusterId")
    List<SubredditClusterEntity> findAllByClusterId(@Param("clusterId") Integer clusterId);

    @Query("SELECT DISTINCT sc.clusterId FROM SubredditClusterEntity sc")
    List<Integer> findAllClusterIds();

    @Query("SELECT COUNT(sc) FROM SubredditClusterEntity sc WHERE sc.clusterId = :clusterId")
    long countByClusterId(@Param("clusterId") Integer clusterId);
}
