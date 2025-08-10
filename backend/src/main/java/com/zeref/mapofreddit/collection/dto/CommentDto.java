package com.zeref.mapofreddit.collection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentDto {
    private String id;
    private String author;
    private String body;
    private Integer score;
    private Double createdUtc;
    private String parentId;
    private String linkId;
    private String subreddit;
}
