package com.microgames.website.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.microgames.website.entities.WebDashboard;

/** Noticias (tabla web_dashboard). */
public interface DashboardRepository extends JpaRepository<WebDashboard, Long> {

    /** Las publicadas en {@code now} (ver NewsStatus): fijadas primero y luego de la más reciente a la más antigua. */
    @Query("""
            select n from WebDashboard n
            where n.datepublished is not null and n.datepublished <= :now
              and (n.expiresAt is null or n.expiresAt > :now)
            order by n.pinned desc, n.datepublished desc, n.id desc
            """)
    List<WebDashboard> findPublished(@Param("now") LocalDateTime now, Limit limit);

    /** Todas, para la herramienta: borradores primero y después por fecha de publicación, de la más nueva. */
    @Query("""
            select n from WebDashboard n
            order by case when n.datepublished is null then 0 else 1 end, n.datepublished desc, n.id desc
            """)
    List<WebDashboard> findAllForAdmin();
}
