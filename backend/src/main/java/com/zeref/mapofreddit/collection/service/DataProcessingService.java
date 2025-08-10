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
     * Extract usernames from collected data
     */
    private Set<String> extractUsernamesFromData(Map<String, Object> collectedData) {
        Set<String> usernames = new HashSet<>();

        try {
            // Extract from comments
            if (collectedData.containsKey("comments")) {
                Object commentsObj = collectedData.get("comments");
                if (commentsObj instanceof CommentsResponseDto) {
                    CommentsResponseDto commentsResponse = (CommentsResponseDto) commentsObj;
                    if (commentsResponse.getComments() != null) {
                        for (CommentDto comment : commentsResponse.getComments()) {
                            String author = comment.getAuthor();
                            if (author != null && !author.isEmpty()) {
                                usernames.add(author);
                            }
                        }
                    }
                } else if (commentsObj instanceof List) {
                    // Fallback for old format
                    List<Map<String, Object>> comments = (List<Map<String, Object>>) commentsObj;
                    for (Map<String, Object> comment : comments) {
                        String author = (String) comment.get("author");
                        if (author != null && !author.isEmpty()) {
                            usernames.add(author);
                        }
                    }
                }
            }

            // Extract from posts
            if (collectedData.containsKey("posts")) {
                Object postsObj = collectedData.get("posts");
                if (postsObj instanceof PostsResponseDto) {
                    PostsResponseDto postsResponse = (PostsResponseDto) postsObj;
                    if (postsResponse.getPosts() != null) {
                        for (PostDto post : postsResponse.getPosts()) {
                            String author = post.getAuthor();
                            if (author != null && !author.isEmpty()) {
                                usernames.add(author);
                            }
                        }
                    }
                } else if (postsObj instanceof List) {
                    // Fallback for old format
                    List<Map<String, Object>> posts = (List<Map<String, Object>>) postsObj;
                    for (Map<String, Object> post : posts) {
                        String author = (String) post.get("author");
                        if (author != null && !author.isEmpty()) {
                            usernames.add(author);
                        }
                    }
                }
            }

            // Extract from submissions (fallback for old format)
            if (collectedData.containsKey("submissions")) {
                Object submissionsObj = collectedData.get("submissions");
                if (submissionsObj instanceof List) {
                    List<Map<String, Object>> submissions = (List<Map<String, Object>>) submissionsObj;
                    for (Map<String, Object> submission : submissions) {
                        String author = (String) submission.get("author");
                        if (author != null && !author.isEmpty()) {
                            usernames.add(author);
                        }
                    }
                }
            }

        } catch (Exception e) {
            log.error("Error extracting usernames from collected data: {}", e.getMessage());
        }

        return usernames;
    }

    /**
     * Update activity counts for a user-subreddit relationship
     */
    private void updateActivityCounts(UserSubredditActivityEntity activity, String username, String subredditName,
            Map<String, Object> collectedData) {
        int commentCount = 0;
        int postCount = 0;
        int totalScore = 0;

        try {
            // Count comments
            if (collectedData.containsKey("comments")) {
                Object commentsObj = collectedData.get("comments");
                if (commentsObj instanceof CommentsResponseDto) {
                    CommentsResponseDto commentsResponse = (CommentsResponseDto) commentsObj;
                    if (commentsResponse.getComments() != null) {
                        for (CommentDto comment : commentsResponse.getComments()) {
                            String author = comment.getAuthor();
                            if (username.equals(author)) {
                                commentCount++;
                                Integer score = comment.getScore();
                                if (score != null) {
                                    totalScore += score;
                                }
                            }
                        }
                    }
                } else if (commentsObj instanceof List) {
                    // Fallback for old format
                    List<Map<String, Object>> comments = (List<Map<String, Object>>) commentsObj;
                    for (Map<String, Object> comment : comments) {
                        String author = (String) comment.get("author");
                        if (username.equals(author)) {
                            commentCount++;
                            Object score = comment.get("score");
                            if (score instanceof Number) {
                                totalScore += ((Number) score).intValue();
                            }
                        }
                    }
                }
            }

            // Count posts
            if (collectedData.containsKey("posts")) {
                Object postsObj = collectedData.get("posts");
                if (postsObj instanceof PostsResponseDto) {
                    PostsResponseDto postsResponse = (PostsResponseDto) postsObj;
                    if (postsResponse.getPosts() != null) {
                        for (PostDto post : postsResponse.getPosts()) {
                            String author = post.getAuthor();
                            if (username.equals(author)) {
                                postCount++;
                                Integer score = post.getScore();
                                if (score != null) {
                                    totalScore += score;
                                }
                            }
                        }
                    }
                } else if (postsObj instanceof List) {
                    // Fallback for old format
                    List<Map<String, Object>> posts = (List<Map<String, Object>>) postsObj;
                    for (Map<String, Object> post : posts) {
                        String author = (String) post.get("author");
                        if (username.equals(author)) {
                            postCount++;
                            Object score = post.get("score");
                            if (score instanceof Number) {
                                totalScore += ((Number) score).intValue();
                            }
                        }
                    }
                }
            }

            // Count submissions
            if (collectedData.containsKey("submissions")) {
                List<Map<String, Object>> submissions = (List<Map<String, Object>>) collectedData.get("submissions");
                for (Map<String, Object> submission : submissions) {
                    String author = (String) submission.get("author");
                    if (username.equals(author)) {
                        postCount++;
                        Object score = submission.get("score");
                        if (score instanceof Number) {
                            totalScore += ((Number) score).intValue();
                        }
                    }
                }
            }

            // Update activity record
            activity.setCommentCount(activity.getCommentCount() + commentCount);
            activity.setPostCount(activity.getPostCount() + postCount);
            activity.setTotalScore(activity.getTotalScore() + totalScore);
            activity.setLastActivity(LocalDateTime.now());

        } catch (Exception e) {
            log.error("Error updating activity counts for user {} in r/{}: {}", username, subredditName,
                    e.getMessage());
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

            // Update subscriber count if available
            if (subredditInfo.containsKey("users")) {
                Object subscribers = subredditInfo.get("users");
                if (subscribers instanceof Number) {
                    subreddit.setSubscribers(((Number) subscribers).intValue());
                    log.info("Updated r/{} subscribers to: {}", subredditName, subscribers);
                }
            }

            // Update display name if available
            if (subredditInfo.containsKey("display_name")) {
                String displayName = (String) subredditInfo.get("display_name");
                if (displayName != null && !displayName.isEmpty()) {
                    subreddit.setDisplayName(displayName);
                }
            }

            // Update description if available
            if (subredditInfo.containsKey("description")) {
                String description = (String) subredditInfo.get("description");
                if (description != null && !description.isEmpty()) {
                    subreddit.setDescription(description);
                }
            }

            subreddit.setLastUpdated(LocalDateTime.now());
            subredditRepository.save(subreddit);

        } catch (Exception e) {
            log.error("Error updating subreddit info for r/{}: {}", subredditName, e.getMessage(), e);
        }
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
