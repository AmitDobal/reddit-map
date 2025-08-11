package com.zeref.mapofreddit.subreddit.repository;

import com.zeref.mapofreddit.activity.entity.UserSubredditActivityEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubredditRepository extends JpaRepository<SubredditEntity, Long> {

        Optional<SubredditEntity> findByName(String name);

        Optional<SubredditEntity> findByDisplayName(String displayName);

        List<SubredditEntity> findByIsActiveTrue();

        Page<SubredditEntity> findByIsActiveTrue(Pageable pageable);

        @Query("SELECT s FROM SubredditEntity s WHERE s.name ILIKE %:query% OR s.displayName ILIKE %:query% OR s.description ILIKE %:query%")
        List<SubredditEntity> searchByNameOrDescription(@Param("query") String query);

        @Query("SELECT s FROM SubredditEntity s WHERE s.name ILIKE %:prefix% ORDER BY s.subscribers DESC")
        List<SubredditEntity> findByNameStartingWithOrderBySubscribersDesc(@Param("prefix") String prefix,
                        Pageable pageable);

        @Query("SELECT s FROM SubredditEntity s WHERE s.subscribers >= :minSubscribers ORDER BY s.subscribers DESC")
        List<SubredditEntity> findTopSubredditsBySubscribers(@Param("minSubscribers") Integer minSubscribers,
                        Pageable pageable);

        @Query("SELECT COUNT(usa) FROM UserSubredditActivityEntity usa WHERE usa.subreddit = :subreddit")
        long countUserSubredditActivityBySubreddit(@Param("subreddit") SubredditEntity subreddit);

        boolean existsByName(String name);
}
