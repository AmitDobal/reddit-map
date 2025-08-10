package com.zeref.mapofreddit.user.entity;

import com.zeref.mapofreddit.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
public class UserEntity extends BaseEntity {

    @Column(name = "username", length = 100, unique = true, nullable = false)
    private String username;

    @Column(name = "karma")
    private Integer karma = 0;

    @Column(name = "created_utc")
    private LocalDateTime createdUtc;

    @Column(name = "last_activity")
    private LocalDateTime lastActivity;

    @Column(name = "is_deleted")
    private Boolean isDeleted = false;
}
