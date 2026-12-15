package com.microgames.website.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import com.microgames.website.entities.WebDashboard;

public interface DashboardRepository extends JpaRepository<WebDashboard, Long> {

    List<WebDashboard> findByTitle(String title);

    long countByCategory(String category);

    List<WebDashboard> findByCategoryOrderByDatepublishedDesc(String category);

    List<WebDashboard> findByAutorOrderByDatepublishedDesc(String autor);

    List<WebDashboard> findTop10ByOrderByDatepublishedDesc();

}
