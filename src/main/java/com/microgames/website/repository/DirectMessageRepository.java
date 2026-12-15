package com.microgames.website.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.microgames.website.entities.DirectMessage;

public interface DirectMessageRepository extends JpaRepository<DirectMessage, Long> {

    /** Últimos mensajes entre a y b que a no ha ocultado, del más nuevo al más antiguo. */
    @Query("SELECT m FROM DirectMessage m "
         + "WHERE ((m.sender.id = :a AND m.recipient.id = :b AND m.hiddenBySender = false) "
         + "    OR (m.sender.id = :b AND m.recipient.id = :a AND m.hiddenByRecipient = false)) "
         + "ORDER BY m.id DESC")
    List<DirectMessage> findLatest(@Param("a") Long a, @Param("b") Long b, Pageable page);

    /** Mensajes entre a y b posteriores a afterId que a no ha ocultado, en orden. */
    @Query("SELECT m FROM DirectMessage m "
         + "WHERE ((m.sender.id = :a AND m.recipient.id = :b AND m.hiddenBySender = false) "
         + "    OR (m.sender.id = :b AND m.recipient.id = :a AND m.hiddenByRecipient = false)) "
         + "AND m.id > :afterId ORDER BY m.id ASC")
    List<DirectMessage> findAfter(@Param("a") Long a, @Param("b") Long b, @Param("afterId") Long afterId,
                                  Pageable page);

    @Modifying
    @Query("UPDATE DirectMessage m SET m.readAt = :now "
         + "WHERE m.recipient.id = :recipient AND m.sender.id = :sender AND m.readAt IS NULL")
    int markRead(@Param("recipient") Long recipient, @Param("sender") Long sender, @Param("now") Instant now);

    /** Filas [senderId, número de mensajes sin leer] para el destinatario. */
    @Query("SELECT m.sender.id, COUNT(m) FROM DirectMessage m "
         + "WHERE m.recipient.id = :recipient AND m.readAt IS NULL GROUP BY m.sender.id")
    List<Object[]> countUnreadBySender(@Param("recipient") Long recipient);
}
