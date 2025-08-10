package com.zeref.mapofreddit.user.repository;

import com.zeref.mapofreddit.user.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsername(String username);

    List<UserEntity> findByIsDeletedFalse();

    @Query("SELECT u FROM UserEntity u WHERE u.username IN :usernames")
    List<UserEntity> findByUsernames(@Param("usernames") List<String> usernames);

    @Query("SELECT u FROM UserEntity u WHERE u.username ILIKE %:query%")
    List<UserEntity> searchByUsername(@Param("query") String query);

    boolean existsByUsername(String username);

    @Query("SELECT COUNT(u) FROM UserEntity u WHERE u.isDeleted = false")
    long countActiveUsers();
}
