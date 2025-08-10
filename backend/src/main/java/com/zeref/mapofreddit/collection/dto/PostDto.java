package com.zeref.mapofreddit.collection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PostDto {
    private String id;
    private String author;
    private String title;
    private String body;
    private Integer score;
    private Double createdUtc;
    private Integer numComments;
    private String subreddit;
    private String url;
}
