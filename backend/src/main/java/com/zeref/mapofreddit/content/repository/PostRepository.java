package com.zeref.mapofreddit.content.repository;

import com.zeref.mapofreddit.content.entity.PostEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PostRepository extends JpaRepository<PostEntity, String> {

    List<PostEntity> findBySubreddit(SubredditEntity subreddit);

    List<PostEntity> findByUser(UserEntity user);

    List<PostEntity> findBySubredditAndUser(SubredditEntity subreddit, UserEntity user);

    @Query("SELECT p FROM PostEntity p WHERE p.subreddit.name = :subredditName")
    List<PostEntity> findBySubredditName(@Param("subredditName") String subredditName);

    @Query("SELECT p FROM PostEntity p WHERE p.user.username = :username")
    List<PostEntity> findByUsername(@Param("username") String username);

    @Query("SELECT p FROM PostEntity p WHERE p.subreddit.name = :subredditName AND p.createdUtc >= :since")
    List<PostEntity> findBySubredditNameAndCreatedAfter(@Param("subredditName") String subredditName,
            @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(p) FROM PostEntity p WHERE p.subreddit.name = :subredditName")
    long countBySubredditName(@Param("subredditName") String subredditName);

    @Query("SELECT COUNT(p) FROM PostEntity p WHERE p.user.username = :username")
    long countByUsername(@Param("username") String username);

    @Query("SELECT p.user.username, COUNT(p) as postCount " +
            "FROM PostEntity p " +
            "WHERE p.subreddit.name = :subredditName " +
            "GROUP BY p.user.username " +
            "ORDER BY postCount DESC")
    List<Object[]> getUserPostCountsBySubreddit(@Param("subredditName") String subredditName);
}
