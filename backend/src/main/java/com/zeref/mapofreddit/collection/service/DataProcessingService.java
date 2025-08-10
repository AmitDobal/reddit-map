package com.zeref.mapofreddit.collection.service;

import com.zeref.mapofreddit.activity.entity.UserSubredditActivityEntity;
import com.zeref.mapofreddit.activity.repository.UserSubredditActivityRepository;
import com.zeref.mapofreddit.collection.dto.CommentsResponseDto;
import com.zeref.mapofreddit.collection.dto.PostsResponseDto;
import com.zeref.mapofreddit.collection.dto.CommentDto;
import com.zeref.mapofreddit.collection.dto.PostDto;
import com.zeref.mapofreddit.content.entity.CommentEntity;
import com.zeref.mapofreddit.content.entity.PostEntity;
import com.zeref.mapofreddit.content.repository.CommentRepository;
import com.zeref.mapofreddit.content.repository.PostRepository;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.subreddit.repository.SubredditRepository;
import com.zeref.mapofreddit.user.entity.UserEntity;
import com.zeref.mapofreddit.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DataProcessingService {

    private final UserRepository userRepository;
    private final SubredditRepository subredditRepository;
    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserSubredditActivityRepository userSubredditActivityRepository;

    /**
     * Process and store user-subreddit relationships from collected data
     */
    public void processUserSubredditRelationships(String subredditName, Map<String, Object> collectedData) {
        log.info("Processing user-subreddit relationships for r/{}", subredditName);

        try {
            // Ensure subreddit exists
            SubredditEntity subreddit = ensureSubredditExists(subredditName);

            // Extract users from collected data
            Set<String> usernames = extractUsernamesFromData(collectedData);
            log.info("Found {} unique users in r/{}", usernames.size(), subredditName);

            // Process each user
            for (String username : usernames) {
                if (username != null && !username.isEmpty() && !"[deleted]".equals(username)) {
                    processUserActivity(username, subreddit, collectedData);
                }
            }

            // Update subreddit statistics
            updateSubredditStatistics(subreddit, usernames.size());

            log.info("Successfully processed {} user relationships for r/{}", usernames.size(), subredditName);

        } catch (Exception e) {
            log.error("Error processing user-subreddit relationships for r/{}: {}", subredditName, e.getMessage(), e);
        }
    }

    /**
     * Process individual user activity
     */
    private void processUserActivity(String username, SubredditEntity subreddit, Map<String, Object> collectedData) {
        try {
            // Ensure user exists
            UserEntity user = ensureUserExists(username);

            // Get or create user-subreddit activity record
            UserSubredditActivityEntity activity = userSubredditActivityRepository
                    .findByUserAndSubreddit(user, subreddit)
                    .orElse(createNewUserSubredditActivity(user, subreddit));

            // Update activity counts based on collected data
            updateActivityCounts(activity, username, subreddit.getName(), collectedData);

            // Save the activity record
            userSubredditActivityRepository.save(activity);

            // Update user's last activity
            user.setLastActivity(LocalDateTime.now());
            userRepository.save(user);

        } catch (Exception e) {
            log.error("Error processing activity for user {} in r/{}: {}", username, subreddit.getName(),
                    e.getMessage());
        }
    }

    /**
     * Extract usernames from collected data using functional approach
     */
    private Set<String> extractUsernamesFromData(Map<String, Object> collectedData) {
        Set<String> usernames = new HashSet<>();

        try {
            // Extract usernames from comments
            extractUsernamesFromComments(collectedData, usernames);

            // Extract usernames from posts
            extractUsernamesFromPosts(collectedData, usernames);

            // Extract usernames from submissions (fallback for old format)
            extractUsernamesFromSubmissions(collectedData, usernames);

        } catch (Exception e) {
            log.error("Error extracting usernames from collected data: {}", e.getMessage());
        }

        return usernames;
    }

    /**
     * Extract usernames from comments using functional approach
     */
    private void extractUsernamesFromComments(Map<String, Object> collectedData, Set<String> usernames) {
        Optional.ofNullable(collectedData.get("comments"))
                .ifPresent(commentsObj -> {
                    if (commentsObj instanceof CommentsResponseDto) {
                        Optional.ofNullable(((CommentsResponseDto) commentsObj).getComments())
                                .ifPresent(comments -> comments.stream()
                                        .map(CommentDto::getAuthor)
                                        .filter(author -> author != null && !author.isEmpty())
                                        .forEach(usernames::add));
                    } else if (commentsObj instanceof List) {
                        ((List<Map<String, Object>>) commentsObj).stream()
                                .map(comment -> (String) comment.get("author"))
                                .filter(author -> author != null && !author.isEmpty())
                                .forEach(usernames::add);
                    }
                });
    }

    /**
     * Extract usernames from posts using functional approach
     */
    private void extractUsernamesFromPosts(Map<String, Object> collectedData, Set<String> usernames) {
        Optional.ofNullable(collectedData.get("posts"))
                .ifPresent(postsObj -> {
                    if (postsObj instanceof PostsResponseDto) {
                        Optional.ofNullable(((PostsResponseDto) postsObj).getPosts())
                                .ifPresent(posts -> posts.stream()
                                        .map(PostDto::getAuthor)
                                        .filter(author -> author != null && !author.isEmpty())
                                        .forEach(usernames::add));
                    } else if (postsObj instanceof List) {
                        ((List<Map<String, Object>>) postsObj).stream()
                                .map(post -> (String) post.get("author"))
                                .filter(author -> author != null && !author.isEmpty())
                                .forEach(usernames::add);
                    }
                });
    }

    /**
     * Extract usernames from submissions using functional approach
     */
    private void extractUsernamesFromSubmissions(Map<String, Object> collectedData, Set<String> usernames) {
        Optional.ofNullable(collectedData.get("submissions"))
                .filter(List.class::isInstance)
                .map(submissions -> (List<Map<String, Object>>) submissions)
                .ifPresent(submissions -> submissions.stream()
                        .map(submission -> (String) submission.get("author"))
                        .filter(author -> author != null && !author.isEmpty())
                        .forEach(usernames::add));
    }

    /**
     * Update activity counts for a user-subreddit relationship using functional
     * approach
     */
    private void updateActivityCounts(UserSubredditActivityEntity activity, String username, String subredditName,
            Map<String, Object> collectedData) {
        try {
            ActivityCounts counts = new ActivityCounts();

            // Count comments and posts using functional approach
            countUserActivity(collectedData, username, counts);

            // Update activity record
            activity.setCommentCount(activity.getCommentCount() + counts.getCommentCount());
            activity.setPostCount(activity.getPostCount() + counts.getPostCount());
            activity.setTotalScore(activity.getTotalScore() + counts.getTotalScore());
            activity.setLastActivity(LocalDateTime.now());

        } catch (Exception e) {
            log.error("Error updating activity counts for user {} in r/{}: {}", username, subredditName,
                    e.getMessage());
        }
    }

    /**
     * Count user activity from collected data using functional approach
     */
    private void countUserActivity(Map<String, Object> collectedData, String username, ActivityCounts counts) {
        // Count comments
        countCommentsForUser(collectedData, username, counts);

        // Count posts
        countPostsForUser(collectedData, username, counts);

        // Count submissions (fallback for old format)
        countSubmissionsForUser(collectedData, username, counts);
    }

    /**
     * Count comments for specific user using functional approach
     */
    private void countCommentsForUser(Map<String, Object> collectedData, String username, ActivityCounts counts) {
        Optional.ofNullable(collectedData.get("comments"))
                .ifPresent(commentsObj -> {
                    if (commentsObj instanceof CommentsResponseDto) {
                        Optional.ofNullable(((CommentsResponseDto) commentsObj).getComments())
                                .ifPresent(comments -> comments.stream()
                                        .filter(comment -> username.equals(comment.getAuthor()))
                                        .forEach(comment -> {
                                            counts.incrementCommentCount();
                                            Optional.ofNullable(comment.getScore())
                                                    .ifPresent(counts::addToTotalScore);
                                        }));
                    } else if (commentsObj instanceof List) {
                        ((List<Map<String, Object>>) commentsObj).stream()
                                .filter(comment -> username.equals(comment.get("author")))
                                .forEach(comment -> {
                                    counts.incrementCommentCount();
                                    Optional.ofNullable(comment.get("score"))
                                            .filter(Number.class::isInstance)
                                            .map(score -> ((Number) score).intValue())
                                            .ifPresent(counts::addToTotalScore);
                                });
                    }
                });
    }

    /**
     * Count posts for specific user using functional approach
     */
    private void countPostsForUser(Map<String, Object> collectedData, String username, ActivityCounts counts) {
        Optional.ofNullable(collectedData.get("posts"))
                .ifPresent(postsObj -> {
                    if (postsObj instanceof PostsResponseDto) {
                        Optional.ofNullable(((PostsResponseDto) postsObj).getPosts())
                                .ifPresent(posts -> posts.stream()
                                        .filter(post -> username.equals(post.getAuthor()))
                                        .forEach(post -> {
                                            counts.incrementPostCount();
                                            Optional.ofNullable(post.getScore())
                                                    .ifPresent(counts::addToTotalScore);
                                        }));
                    } else if (postsObj instanceof List) {
                        ((List<Map<String, Object>>) postsObj).stream()
                                .filter(post -> username.equals(post.get("author")))
                                .forEach(post -> {
                                    counts.incrementPostCount();
                                    Optional.ofNullable(post.get("score"))
                                            .filter(Number.class::isInstance)
                                            .map(score -> ((Number) score).intValue())
                                            .ifPresent(counts::addToTotalScore);
                                });
                    }
                });
    }

    /**
     * Count submissions for specific user using functional approach
     */
    private void countSubmissionsForUser(Map<String, Object> collectedData, String username, ActivityCounts counts) {
        Optional.ofNullable(collectedData.get("submissions"))
                .filter(List.class::isInstance)
                .map(submissions -> (List<Map<String, Object>>) submissions)
                .ifPresent(submissions -> submissions.stream()
                        .filter(submission -> username.equals(submission.get("author")))
                        .forEach(submission -> {
                            counts.incrementPostCount();
                            Optional.ofNullable(submission.get("score"))
                                    .filter(Number.class::isInstance)
                                    .map(score -> ((Number) score).intValue())
                                    .ifPresent(counts::addToTotalScore);
                        }));
    }

    /**
     * Helper class to track activity counts
     */
    private static class ActivityCounts {
        private int commentCount = 0;
        private int postCount = 0;
        private int totalScore = 0;

        public void incrementCommentCount() {
            commentCount++;
        }

        public void incrementPostCount() {
            postCount++;
        }

        public void addToTotalScore(int score) {
            totalScore += score;
        }

        public int getCommentCount() {
            return commentCount;
        }

        public int getPostCount() {
            return postCount;
        }

        public int getTotalScore() {
            return totalScore;
        }
    }

    /**
     * Ensure subreddit exists, create if not
     */
    private SubredditEntity ensureSubredditExists(String subredditName) {
        return subredditRepository.findByName(subredditName)
                .orElseGet(() -> {
                    SubredditEntity newSubreddit = new SubredditEntity();
                    newSubreddit.setName(subredditName);
                    newSubreddit.setDisplayName(subredditName);
                    newSubreddit.setDescription("Data collected from Reddit API");
                    newSubreddit.setSubscribers(0); // Will be updated when subreddit info is collected
                    newSubreddit.setActiveUsers(0);
                    newSubreddit.setCreatedUtc(LocalDateTime.now());
                    newSubreddit.setLastUpdated(LocalDateTime.now());
                    newSubreddit.setIsActive(true);
                    return subredditRepository.save(newSubreddit);
                });
    }

    /**
     * Update subreddit with information from API
     */
    public void updateSubredditInfo(String subredditName, Map<String, Object> subredditInfo) {
        try {
            SubredditEntity subreddit = subredditRepository.findByName(subredditName)
                    .orElseGet(() -> ensureSubredditExists(subredditName));

            // Extract subscriber count using functional approach
            Integer subscriberCount = extractSubscriberCount(subredditInfo, subredditName);

            // Update subscriber count if found
            Optional.ofNullable(subscriberCount)
                    .filter(count -> count > 0)
                    .ifPresentOrElse(
                            count -> {
                                subreddit.setSubscribers(count);
                                log.info("Updated r/{} subscribers to: {}", subredditName, count);
                            },
                            () -> log.warn("No valid subscriber count found for r/{} in data: {}",
                                    subredditName, subredditInfo.keySet()));

            // Update display name and description using functional approach
            updateSubredditField(subredditInfo, "display_name", subreddit::setDisplayName);
            updateSubredditField(subredditInfo, "description", subreddit::setDescription);

            subreddit.setLastUpdated(LocalDateTime.now());
            subredditRepository.save(subreddit);

        } catch (Exception e) {
            log.error("Error updating subreddit info for r/{}: {}", subredditName, e.getMessage(), e);
        }
    }

    /**
     * Extract subscriber count from multiple possible sources using functional
     * approach
     */
    private Integer extractSubscriberCount(Map<String, Object> subredditInfo, String subredditName) {
        return Stream.of(
                extractNumberFromKey(subredditInfo, "actualSubscribers", "actualSubscribers"),
                extractNumberFromKey(subredditInfo, "users", "users"),
                extractNumberFromNestedMap(subredditInfo, "subredditInfo", "subscribers", "subredditInfo.subscribers"))
                .filter(Optional::isPresent)
                .map(Optional::get)
                .findFirst()
                .orElse(null);
    }

    /**
     * Extract number from a specific key in the map
     */
    private Optional<Integer> extractNumberFromKey(Map<String, Object> data, String key, String logPrefix) {
        return Optional.ofNullable(data.get(key))
                .filter(Number.class::isInstance)
                .map(value -> {
                    Integer result = ((Number) value).intValue();
                    log.info("Found {} for r/{}: {}", logPrefix, data.get("subreddit"), result);
                    return result;
                });
    }

    /**
     * Extract number from a nested map structure
     */
    private Optional<Integer> extractNumberFromNestedMap(Map<String, Object> data, String outerKey,
            String innerKey, String logPrefix) {
        return Optional.ofNullable(data.get(outerKey))
                .filter(Map.class::isInstance)
                .map(value -> (Map<String, Object>) value)
                .flatMap(nestedMap -> extractNumberFromKey(nestedMap, innerKey, logPrefix));
    }

    /**
     * Update subreddit field if value is present and valid
     */
    private void updateSubredditField(Map<String, Object> data, String key,
            java.util.function.Consumer<String> setter) {
        Optional.ofNullable(data.get(key))
                .map(Object::toString)
                .filter(value -> !value.isEmpty())
                .ifPresent(setter);
    }

    /**
     * Ensure user exists, create if not
     */
    private UserEntity ensureUserExists(String username) {
        return userRepository.findByUsername(username)
                .orElseGet(() -> {
                    UserEntity newUser = new UserEntity();
                    newUser.setUsername(username);
                    newUser.setKarma(0);
                    newUser.setCreatedUtc(LocalDateTime.now());
                    newUser.setLastActivity(LocalDateTime.now());
                    newUser.setIsDeleted(false);
                    return userRepository.save(newUser);
                });
    }

    /**
     * Create new user-subreddit activity record
     */
    private UserSubredditActivityEntity createNewUserSubredditActivity(UserEntity user, SubredditEntity subreddit) {
        UserSubredditActivityEntity activity = new UserSubredditActivityEntity();
        activity.setUser(user);
        activity.setSubreddit(subreddit);
        activity.setCommentCount(0);
        activity.setPostCount(0);
        activity.setTotalScore(0);
        activity.setFirstActivity(LocalDateTime.now());
        activity.setLastActivity(LocalDateTime.now());
        return activity;
    }

    /**
     * Update subreddit statistics
     */
    private void updateSubredditStatistics(SubredditEntity subreddit, int uniqueUsers) {
        subreddit.setActiveUsers(uniqueUsers);
        subreddit.setLastUpdated(LocalDateTime.now());
        subredditRepository.save(subreddit);
    }

    /**
     * Get user-subreddit relationships for similarity calculation
     */
    public Map<String, Set<String>> getUserSubredditRelationships() {
        log.info("Building user-subreddit relationship matrix for similarity calculation");

        Map<String, Set<String>> userSubredditMap = new HashMap<>();
        Map<String, Set<String>> subredditUserMap = new HashMap<>();

        try {
            // Get all user-subreddit activities
            List<UserSubredditActivityEntity> activities = userSubredditActivityRepository.findAll();

            for (UserSubredditActivityEntity activity : activities) {
                String username = activity.getUser().getUsername();
                String subredditName = activity.getSubreddit().getName();

                // Add to user-subreddit map
                userSubredditMap.computeIfAbsent(username, k -> new HashSet<>()).add(subredditName);

                // Add to subreddit-user map
                subredditUserMap.computeIfAbsent(subredditName, k -> new HashSet<>()).add(username);
            }

            log.info("Built relationship matrix with {} users and {} subreddits",
                    userSubredditMap.size(), subredditUserMap.size());

            return userSubredditMap;

        } catch (Exception e) {
            log.error("Error building user-subreddit relationship matrix: {}", e.getMessage(), e);
            return new HashMap<>();
        }
    }

    /**
     * Get users for a specific subreddit
     */
    public Set<String> getUsersForSubreddit(String subredditName) {
        try {
            List<UserEntity> users = userSubredditActivityRepository.findUsersBySubredditName(subredditName);
            return users.stream()
                    .map(UserEntity::getUsername)
                    .collect(Collectors.toSet());
        } catch (Exception e) {
            log.error("Error getting users for subreddit {}: {}", subredditName, e.getMessage());
            return new HashSet<>();
        }
    }

    /**
     * Get subreddits for a specific user
     */
    public Set<String> getSubredditsForUser(String username) {
        try {
            List<SubredditEntity> subreddits = userSubredditActivityRepository.findSubredditsByUsername(username);
            return subreddits.stream()
                    .map(SubredditEntity::getName)
                    .collect(Collectors.toSet());
        } catch (Exception e) {
            log.error("Error getting subreddits for user {}: {}", username, e.getMessage());
            return new HashSet<>();
        }
    }

    /**
     * Get statistics about the collected data
     */
    public Map<String, Object> getDataStatistics() {
        Map<String, Object> stats = new HashMap<>();

        try {
            stats.put("totalUsers", userRepository.countActiveUsers());
            stats.put("totalSubreddits", subredditRepository.count());
            stats.put("totalUserSubredditRelationships", userSubredditActivityRepository.count());
            stats.put("totalComments", commentRepository.count());
            stats.put("totalPosts", postRepository.count());

            // Get top subreddits by user count
            List<Object[]> subredditUserCounts = userSubredditActivityRepository.getSubredditUserCounts();
            stats.put("topSubredditsByUsers", subredditUserCounts.stream()
                    .limit(10)
                    .collect(Collectors.toList()));

            // Get top users by subreddit count
            List<Object[]> userSubredditCounts = userSubredditActivityRepository.getUserSubredditCounts();
            stats.put("topUsersBySubreddits", userSubredditCounts.stream()
                    .limit(10)
                    .collect(Collectors.toList()));

        } catch (Exception e) {
            log.error("Error getting data statistics: {}", e.getMessage());
        }

        return stats;
    }
}
