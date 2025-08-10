package com.zeref.mapofreddit.collection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CommentsResponseDto {
    private List<CommentDto> comments;
    private Integer count;
    private Integer uniqueUsers;
    private List<String> uniqueUserList;
}
