package com.zeref.mapofreddit.collection.transformer;

import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import com.zeref.mapofreddit.user.entity.UserEntity;
import com.zeref.mapofreddit.content.entity.CommentEntity;
import com.zeref.mapofreddit.content.entity.PostEntity;

import java.util.List;

/**
 * Interface for transforming external API responses to our internal entities
 */
public interface DataTransformer<T> {

    /**
     * Transform external API response to our subreddit entity
     * 
     * @param externalData External API response data
     * @return Transformed subreddit entity
     */
    SubredditEntity transformToSubreddit(T externalData);

    /**
     * Transform external API response to our user entity
     * 
     * @param externalData External API response data
     * @return Transformed user entity
     */
    UserEntity transformToUser(T externalData);

    /**
     * Transform external API response to our comment entity
     * 
     * @param externalData External API response data
     * @return Transformed comment entity
     */
    CommentEntity transformToComment(T externalData);

    /**
     * Transform external API response to our post entity
     * 
     * @param externalData External API response data
     * @return Transformed post entity
     */
    PostEntity transformToPost(T externalData);

    /**
     * Transform a list of external API responses to our entities
     * 
     * @param externalDataList List of external API response data
     * @return List of transformed entities
     */
    List<SubredditEntity> transformToSubreddits(List<T> externalDataList);

    /**
     * Transform a list of external API responses to our user entities
     * 
     * @param externalDataList List of external API response data
     * @return List of transformed user entities
     */
    List<UserEntity> transformToUsers(List<T> externalDataList);

    /**
     * Transform a list of external API responses to our comment entities
     * 
     * @param externalDataList List of external API response data
     * @return List of transformed comment entities
     */
    List<CommentEntity> transformToComments(List<T> externalDataList);

    /**
     * Transform a list of external API responses to our post entities
     * 
     * @param externalDataList List of external API response data
     * @return List of transformed post entities
     */
    List<PostEntity> transformToPosts(List<T> externalDataList);
}
