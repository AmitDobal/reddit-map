package com.zeref.mapofreddit.clustering.repository;

import com.zeref.mapofreddit.clustering.entity.SubredditSimilarityEntity;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubredditSimilarityRepository extends JpaRepository<SubredditSimilarityEntity, Long> {

    Optional<SubredditSimilarityEntity> findBySubredditAAndSubredditB(SubredditEntity subredditA,
            SubredditEntity subredditB);

    List<SubredditSimilarityEntity> findBySubredditA(SubredditEntity subreddit);

    List<SubredditSimilarityEntity> findBySubredditB(SubredditEntity subreddit);

    @Query("SELECT ss FROM SubredditSimilarityEntity ss WHERE " +
            "(ss.subredditA.name = :subredditName OR ss.subredditB.name = :subredditName) " +
            "AND ss.jaccardSimilarity >= :minSimilarity " +
            "ORDER BY ss.jaccardSimilarity DESC")
    List<SubredditSimilarityEntity> findSimilaritiesBySubredditName(
            @Param("subredditName") String subredditName,
            @Param("minSimilarity") Float minSimilarity);

    @Query("SELECT ss FROM SubredditSimilarityEntity ss WHERE " +
            "ss.jaccardSimilarity >= :minSimilarity " +
            "ORDER BY ss.jaccardSimilarity DESC")
    List<SubredditSimilarityEntity> findAllSimilaritiesAboveThreshold(@Param("minSimilarity") Float minSimilarity);

    @Query("SELECT ss FROM SubredditSimilarityEntity ss WHERE " +
            "ss.subredditA.name = :subredditName OR ss.subredditB.name = :subredditName")
    List<SubredditSimilarityEntity> findAllSimilaritiesForSubreddit(@Param("subredditName") String subredditName);

    @Query("SELECT COUNT(ss) FROM SubredditSimilarityEntity ss WHERE ss.jaccardSimilarity >= :minSimilarity")
    long countSimilaritiesAboveThreshold(@Param("minSimilarity") Float minSimilarity);

    @Query("SELECT AVG(ss.jaccardSimilarity) FROM SubredditSimilarityEntity ss WHERE ss.jaccardSimilarity > 0")
    Double getAverageSimilarity();

    @Query("SELECT MAX(ss.jaccardSimilarity) FROM SubredditSimilarityEntity ss")
    Float getMaxSimilarity();
}
