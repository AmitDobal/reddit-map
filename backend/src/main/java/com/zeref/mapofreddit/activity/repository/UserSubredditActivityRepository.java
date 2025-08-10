package com.zeref.mapofreddit.activity.repository;

import com.zeref.mapofreddit.activity.entity.UserSubredditActivityEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserSubredditActivityRepository extends JpaRepository<UserSubredditActivityEntity, Long> {

    Optional<UserSubredditActivityEntity> findByUserAndSubreddit(UserEntity user, SubredditEntity subreddit);

    List<UserSubredditActivityEntity> findByUser(UserEntity user);

    List<UserSubredditActivityEntity> findBySubreddit(SubredditEntity subreddit);

    @Query("SELECT usa FROM UserSubredditActivityEntity usa WHERE usa.subreddit.name = :subredditName")
    List<UserSubredditActivityEntity> findBySubredditName(@Param("subredditName") String subredditName);

    @Query("SELECT usa FROM UserSubredditActivityEntity usa WHERE usa.user.username = :username")
    List<UserSubredditActivityEntity> findByUsername(@Param("username") String username);

    @Query("SELECT DISTINCT usa.user FROM UserSubredditActivityEntity usa WHERE usa.subreddit.name = :subredditName")
    List<UserEntity> findUsersBySubredditName(@Param("subredditName") String subredditName);

    @Query("SELECT DISTINCT usa.subreddit FROM UserSubredditActivityEntity usa WHERE usa.user.username = :username")
    List<SubredditEntity> findSubredditsByUsername(@Param("username") String username);

    @Query("SELECT COUNT(DISTINCT usa.user) FROM UserSubredditActivityEntity usa WHERE usa.subreddit.name = :subredditName")
    long countUniqueUsersBySubreddit(@Param("subredditName") String subredditName);

    @Query("SELECT COUNT(DISTINCT usa.subreddit) FROM UserSubredditActivityEntity usa WHERE usa.user.username = :username")
    long countSubredditsByUser(@Param("username") String username);

    @Query("SELECT usa.subreddit.name, COUNT(DISTINCT usa.user) as userCount " +
            "FROM UserSubredditActivityEntity usa " +
            "GROUP BY usa.subreddit.name " +
            "ORDER BY userCount DESC")
    List<Object[]> getSubredditUserCounts();

    @Query("SELECT usa.user.username, COUNT(DISTINCT usa.subreddit) as subredditCount " +
            "FROM UserSubredditActivityEntity usa " +
            "GROUP BY usa.user.username " +
            "ORDER BY subredditCount DESC")
    List<Object[]> getUserSubredditCounts();
}
