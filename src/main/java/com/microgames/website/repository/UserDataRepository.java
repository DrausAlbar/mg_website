package com.microgames.website.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.microgames.website.entities.UserData;

public interface UserDataRepository extends JpaRepository<UserData, Long> {

    Optional<UserData> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("SELECT u.id FROM UserData u WHERE u.email = :email")
    Optional<Long> findIdByEmail(@Param("email") String email);

    @Query("SELECT u FROM UserData u " +
           "LEFT JOIN FETCH u.userSecurity " +
           "LEFT JOIN FETCH u.userProfile " +
           "LEFT JOIN FETCH u.userAuthority ua " +
           "LEFT JOIN FETCH ua.authority " +
           "WHERE u.email = :email")
    Optional<UserData> findByEmailForLogin(@Param("email") String email);

    /** Vacío si el usuario ya no existe. */
    @Query("SELECT new com.microgames.website.repository.AccountStatus(u.isBanned, s.passwordChangedAt) "
         + "FROM UserData u LEFT JOIN u.userSecurity s WHERE u.id = :id")
    Optional<AccountStatus> findAccountStatus(@Param("id") Long id);
}
