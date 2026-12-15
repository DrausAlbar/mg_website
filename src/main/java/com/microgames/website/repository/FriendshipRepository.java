package com.microgames.website.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.microgames.website.entities.Friendship;
import com.microgames.website.entities.FriendshipStatus;

public interface FriendshipRepository extends JpaRepository<Friendship, Long> {

    /** low y high ordenados por id. */
    @Query("SELECT f FROM Friendship f WHERE f.userLow.id = :low AND f.userHigh.id = :high")
    Optional<Friendship> findPair(@Param("low") Long low, @Param("high") Long high);

    /** Todas las relaciones (amistades y solicitudes) en las que participa el usuario. */
    @Query("SELECT f FROM Friendship f WHERE f.userLow.id = :userId OR f.userHigh.id = :userId")
    List<Friendship> findAllForUser(@Param("userId") Long userId);

    @Query("SELECT COUNT(f) FROM Friendship f WHERE f.requester.id = :userId AND f.status = :status")
    long countSentWithStatus(@Param("userId") Long userId, @Param("status") FriendshipStatus status);

    /** Solicitudes recibidas pendientes. */
    @Query("SELECT COUNT(f) FROM Friendship f "
         + "WHERE (f.userLow.id = :userId OR f.userHigh.id = :userId) "
         + "AND f.requester.id <> :userId AND f.status = com.microgames.website.entities.FriendshipStatus.PENDING")
    long countIncomingPending(@Param("userId") Long userId);
}
