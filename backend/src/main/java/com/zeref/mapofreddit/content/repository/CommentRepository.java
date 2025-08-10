package com.zeref.mapofreddit.content.repository;

import com.zeref.mapofreddit.content.entity.CommentEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<CommentEntity, String> {

    List<CommentEntity> findBySubreddit(SubredditEntity subreddit);

    List<CommentEntity> findByUser(UserEntity user);

    List<CommentEntity> findBySubredditAndUser(SubredditEntity subreddit, UserEntity user);

    @Query("SELECT c FROM CommentEntity c WHERE c.subreddit.name = :subredditName")
    List<CommentEntity> findBySubredditName(@Param("subredditName") String subredditName);

    @Query("SELECT c FROM CommentEntity c WHERE c.user.username = :username")
    List<CommentEntity> findByUsername(@Param("username") String username);

    @Query("SELECT c FROM CommentEntity c WHERE c.subreddit.name = :subredditName AND c.createdUtc >= :since")
    List<CommentEntity> findBySubredditNameAndCreatedAfter(@Param("subredditName") String subredditName,
            @Param("since") LocalDateTime since);

    @Query("SELECT COUNT(c) FROM CommentEntity c WHERE c.subreddit.name = :subredditName")
    long countBySubredditName(@Param("subredditName") String subredditName);

    @Query("SELECT COUNT(c) FROM CommentEntity c WHERE c.user.username = :username")
    long countByUsername(@Param("username") String username);

    @Query("SELECT c.user.username, COUNT(c) as commentCount " +
            "FROM CommentEntity c " +
            "WHERE c.subreddit.name = :subredditName " +
            "GROUP BY c.user.username " +
            "ORDER BY commentCount DESC")
    List<Object[]> getUserCommentCountsBySubreddit(@Param("subredditName") String subredditName);
}
