package com.example.cgroove.repository;

import com.example.cgroove.entity.ClubJoin;
import com.example.cgroove.enums.ClubJoinStatus;
import com.example.cgroove.repository.custom.ClubJoinRepositoryCustom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClubJoinRepository extends JpaRepository<ClubJoin, Long> , ClubJoinRepositoryCustom {
    Optional<ClubJoin> findByUser_UserIdAndClub_ClubId(Long userId, Long clubId);

    boolean existsByUser_UserIdAndClub_ClubIdAndStatus(Long userId, Long clubId, ClubJoinStatus status);

    @Query("SELECT cj.club.clubId FROM ClubJoin cj WHERE cj.user.userId = :userId AND cj.status = :status")
    List<Long> findClubIdsByUserIdAndStatus(@Param("userId") Long userId, @Param("status") ClubJoinStatus status);

    @Modifying()
    @Query("UPDATE ClubJoin cj SET cj.status = :status WHERE cj.user.userId = :userId")
    void softDeleteByUserId(@Param("userId") Long userId, @Param("status") ClubJoinStatus status);

    @Modifying()
    @Query("UPDATE ClubJoin cj SET cj.status = :status WHERE cj.club.clubId = :clubId")
    void softDeleteByClubId(@Param("clubId") Long clubId, @Param("status") ClubJoinStatus status);
}