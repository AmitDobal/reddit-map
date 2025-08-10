package com.zeref.mapofreddit.collection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubredditInfoDto {
    private String name;
    private String displayName;
    private String description;
    private Integer subscribers;
    private Integer activeUsers;
    private String publicDescription;
    private String url;
    private Boolean isActive;
}
