package com.zeref.mapofreddit.collection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubredditResponseDto {
    private SubredditInfoDto subredditInfo;
    private Integer count;
    private Integer subscribers;
}
