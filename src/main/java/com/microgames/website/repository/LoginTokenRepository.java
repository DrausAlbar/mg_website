package com.microgames.website.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.microgames.website.entities.LoginToken;

public interface LoginTokenRepository extends JpaRepository<LoginToken, Long> {

    @Modifying
    @Query("delete from LoginToken t where t.expiresAtEpoch < :limit")
    void deleteExpiredBefore(@Param("limit") long limit);
}
