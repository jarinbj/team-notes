package com.testgorillabluestaq.team_notes.repository;

import com.testgorillabluestaq.team_notes.domain.Note;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

public interface NoteRepository extends JpaRepository<Note, Long> {
    List<Note> findByTeamIdInOrderByUpdatedAtDesc(Collection<Long> teamIds);

    @Query("""
        SELECT n FROM Note n
        WHERE n.teamId IN :teamIds
          AND (:q IS NULL OR LOWER(n.title) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(n.content) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(COALESCE(n.tags, '')) LIKE LOWER(CONCAT('%', :q, '%')))
        ORDER BY n.updatedAt DESC
        """)
    List<Note> searchAccessible(@Param("teamIds") Collection<Long> teamIds, @Param("q") String query);
}