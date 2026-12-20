package com.microgames.website.services;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.microgames.website.dto.NewsForm;
import com.microgames.website.dto.NewsView;
import com.microgames.website.entities.NewsCategory;
import com.microgames.website.entities.NewsGame;
import com.microgames.website.entities.WebDashboard;
import com.microgames.website.repository.DashboardRepository;

/** Edición de las noticias desde la herramienta de administración (solo personal). */
@Service
public class NewsAdminService {

    private final DashboardRepository news;

    public NewsAdminService(DashboardRepository news) {
        this.news = news;
    }

    @Transactional(readOnly = true)
    public List<NewsView> rows() {
        LocalDateTime now = LocalDateTime.now();
        return news.findAllForAdmin().stream().map(n -> NewsView.of(n, now)).toList();
    }

    /** Formulario vacío para una noticia nueva, con el autor ya puesto. */
    public NewsForm blankForm(String autor) {
        NewsForm form = new NewsForm();
        form.setAutor(autor);
        form.setCategory(NewsCategory.NOVEDADES.name());
        form.setGame(NewsGame.GENERAL.name());
        return form;
    }

    @Transactional(readOnly = true)
    public Optional<NewsForm> formFor(Long id) {
        return news.findById(id).map(NewsAdminService::toForm);
    }

    /**
     * Crea (id null) o cambia una noticia. Devuelve los errores; si hay alguno no guarda nada.
     *
     * @param publishNow si se pulsó "Publicar ahora"
     */
    @Transactional
    public SaveResult save(Long id, NewsForm form, boolean publishNow) {
        WebDashboard n = id == null ? new WebDashboard() : news.findById(id).orElse(null);
        if (n == null) {
            return new SaveResult(List.of("Esa noticia no existe."), null);
        }
        NewsFormValidator.Result result = NewsFormValidator.validate(form, publishNow, LocalDateTime.now());
        if (!result.ok()) {
            return new SaveResult(result.errors(), null);
        }
        apply(result.clean(), n);
        return new SaveResult(List.of(), news.save(n).getId());
    }

    /** Errores (vacío si se guardó) y el id de la noticia guardada. */
    public record SaveResult(List<String> errors, Long id) {
    }

    @Transactional
    public void delete(Long id) {
        news.deleteById(id);
    }

    private static void apply(NewsFormValidator.Clean c, WebDashboard n) {
        n.setTitle(c.title());
        n.setAutor(c.autor());
        n.setCategory(c.category().name());
        n.setGame(c.game().name());
        n.setSummary(c.summary());
        n.setNews(c.body());
        n.setPinned(c.pinned());
        n.setDatepublished(c.publishedAt());
        n.setExpiresAt(c.expiresAt());
    }

    private static NewsForm toForm(WebDashboard n) {
        NewsForm form = new NewsForm();
        form.setTitle(n.getTitle());
        form.setAutor(n.getAutor());
        form.setCategory(n.getCategory());
        form.setGame(n.getGame());
        form.setSummary(n.getSummary() == null ? "" : n.getSummary());
        form.setBody(n.getNews());
        form.setPinned(n.isPinned());
        form.setPublishedAt(dateTimeLocal(n.getDatepublished()));
        form.setExpiresAt(dateTimeLocal(n.getExpiresAt()));
        return form;
    }

    /** Valor para un campo datetime-local (sin segundos). */
    private static String dateTimeLocal(LocalDateTime t) {
        return t == null ? "" : t.withSecond(0).withNano(0).toString();
    }
}
