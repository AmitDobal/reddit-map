package com.zeref.mapofreddit.subreddit.mapper;

import com.zeref.mapofreddit.subreddit.dto.SubredditDto;
import com.zeref.mapofreddit.subreddit.entity.SubredditEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper(componentModel = "spring")
public interface SubredditMapper {

    SubredditMapper INSTANCE = Mappers.getMapper(SubredditMapper.class);

    @Mapping(source = "displayName", target = "displayName")
    @Mapping(source = "isActive", target = "isActive")
    SubredditDto toDto(SubredditEntity entity);

    @Mapping(source = "displayName", target = "displayName")
    @Mapping(source = "isActive", target = "isActive")
    SubredditEntity toEntity(SubredditDto dto);

    List<SubredditDto> toDtoList(List<SubredditEntity> entities);

    List<SubredditEntity> toEntityList(List<SubredditDto> dtos);
}
