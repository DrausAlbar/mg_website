package com.microgames.website.dto;

import java.time.LocalDateTime;

import com.microgames.website.entities.NewsCategory;
import com.microgames.website.entities.NewsGame;
import com.microgames.website.entities.NewsStatus;
import com.microgames.website.entities.WebDashboard;
import com.microgames.website.util.NewsMarkdown;

/**
 * Noticia lista para mostrar. {@code bodyHtml} ya es HTML seguro (NewsMarkdown escapa el texto), así que la plantilla
 * puede usar th:utext con él.
 */
public record NewsView(Long id, String title, String autor, String categoryLabel, String gameLabel,
                       LocalDateTime publishedAt, LocalDateTime expiresAt, String summary, String bodyHtml,
                       boolean pinned, NewsStatus status) {

    public static NewsView of(WebDashboard n, LocalDateTime now) {
        return new NewsView(n.getId(), n.getTitle(), n.getAutor(), NewsCategory.labelOf(n.getCategory()),
                NewsGame.fromCode(n.getGame()).getLabel(), n.getDatepublished(), n.getExpiresAt(), n.getSummary(),
                NewsMarkdown.toHtml(n.getNews()), n.isPinned(), n.statusAt(now));
    }

    public boolean hasSummary() {
        return summary != null && !summary.isBlank();
    }
}
