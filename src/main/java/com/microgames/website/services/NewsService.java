package com.microgames.website.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.dto.NewsView;
import com.microgames.website.repository.DashboardRepository;

/** Lectura de las noticias para los jugadores: la portada y la página de cada noticia. */
@Service
public class NewsService {

    /** Cuántas noticias salen en Inicio. */
    public static final int HOME_LIMIT = 10;

    private final DashboardRepository news;

    public NewsService(DashboardRepository news) {
        this.news = news;
    }

    @Transactional(readOnly = true)
    public List<NewsView> home() {
        LocalDateTime now = LocalDateTime.now();
        return news.findPublished(now, Limit.of(HOME_LIMIT)).stream().map(n -> NewsView.of(n, now)).toList();
    }

    /** La noticia si está publicada; el personal también ve borradores, programadas y caducadas (vista previa). */
    @Transactional(readOnly = true)
    public Optional<NewsView> detail(Long id, boolean staff) {
        LocalDateTime now = LocalDateTime.now();
        return news.findById(id).map(n -> NewsView.of(n, now)).filter(v -> staff || v.status().isVisible());
    }
}
