package com.microgames.website.entities;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

/**
 * Noticia de la portada. Su estado sale de las fechas (ver {@link NewsStatus}): sin fecha de publicación es un
 * borrador, con fecha futura está programada y deja de salir al llegar {@code expiresAt}. Las fijadas van delante.
 * El cuerpo ({@code news}) es Markdown sencillo (ver {@code NewsMarkdown}); el resumen, texto plano.
 * Las columnas añadidas a la tabla original están en sql/web_dashboard-noticias.sql (producción usa validate).
 */
@Entity
@Table(name = "web_dashboard")
public class WebDashboard {

    public static final int MAX_TITLE = 150;
    public static final int MAX_AUTHOR = 100;
    public static final int MAX_SUMMARY = 300;
    /** TEXT admite 65 535 bytes; en UTF-8 un carácter puede ocupar 4. */
    public static final int MAX_BODY = 15_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "autor", nullable = false, length = 255)
    private String autor;

    /** Cuándo se publica (hora del servidor); null = borrador. */
    @Column
    private LocalDateTime datepublished;

    /** Código de {@link NewsCategory} (las filas antiguas pueden tener texto libre). */
    @Column(name = "category", nullable = false, length = 255)
    private String category;

    @Lob
    @Column(columnDefinition = "TEXT", nullable = false)
    private String news;

    /** Entradilla para la portada; null = la portada muestra el cuerpo entero. */
    @Column(name = "summary", length = MAX_SUMMARY)
    private String summary;

    /** Fijada: sale la primera en la portada mientras esté publicada. */
    @Column(name = "pinned", nullable = false, columnDefinition = "BIT(1) NOT NULL DEFAULT 0")
    private boolean pinned;

    /** Desde cuándo deja de salir; null = no caduca. */
    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    /** Código de {@link NewsGame}. */
    @Column(name = "game", nullable = false, columnDefinition = "VARCHAR(30) NOT NULL DEFAULT 'GENERAL'")
    private String game = NewsGame.GENERAL.name();

    public NewsStatus statusAt(LocalDateTime now) {
        return NewsStatus.of(datepublished, expiresAt, now);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAutor() {
        return autor;
    }

    public void setAutor(String autor) {
        this.autor = autor;
    }

    public LocalDateTime getDatepublished() {
        return datepublished;
    }

    public void setDatepublished(LocalDateTime datepublished) {
        this.datepublished = datepublished;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getNews() {
        return news;
    }

    public void setNews(String news) {
        this.news = news;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDateTime expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getGame() {
        return game;
    }

    public void setGame(String game) {
        this.game = game;
    }
}
