package com.microgames.website.services;

import java.util.List;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.microgames.website.dto.SocialViews.InviteGameView;

/**
 * Partidas de Fallen Empire a las que un usuario puede invitar a un amigo. Las tablas fe_* son del juego: aquí solo se
 * leen, con SQL directo (igual que el juego lee user_profile de la web). Unirse lo decide siempre el juego.
 */
@Service
public class GameInviteService {

    /** Solo las pruebas de batalla: es el único tipo de partida que ven los jugadores. */
    private static final String INVITABLE_TYPE = "BATTLE_TEST";

    private final JdbcTemplate jdbc;

    public GameInviteService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Partidas en las que está "me", sin terminar, con plazas libres y en las que el amigo aún no está; las más
     * recientes primero.
     */
    public List<InviteGameView> invitableGames(Long me, Long friend) {
        try {
            return jdbc.query("""
                    SELECT g.id, g.name FROM fe_game g
                    JOIN fe_game_type t ON t.id = g.game_type_id
                    JOIN fe_game_player mine ON mine.game_id = g.id AND mine.user_id = ?
                    WHERE g.status <> 'FINISHED' AND t.code = ?
                      AND (SELECT COUNT(*) FROM fe_game_player p WHERE p.game_id = g.id) < g.max_players
                      AND NOT EXISTS (SELECT 1 FROM fe_game_player f WHERE f.game_id = g.id AND f.user_id = ?)
                    ORDER BY g.id DESC
                    """, (rs, i) -> new InviteGameView(rs.getLong(1), rs.getString(2)), me, INVITABLE_TYPE, friend);
        } catch (DataAccessException e) {
            return List.of();   // sin las tablas del juego (otra BD, pruebas): no hay partidas
        }
    }
}
