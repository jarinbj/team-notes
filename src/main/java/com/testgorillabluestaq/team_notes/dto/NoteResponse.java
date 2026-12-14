package com.testgorillabluestaq.team_notes.dto;

import com.testgorillabluestaq.team_notes.domain.Note;
import java.time.Instant;

public record NoteResponse(
        Long id, Long teamId, Long authorId, Long updatedBy,
        String title, String content, String tags,
        Long version, Instant createdAt, Instant updatedAt
) {
    public static NoteResponse from(Note note) {
        return new NoteResponse(
                note.getId(), note.getTeamId(), note.getAuthorId(), note.getUpdatedBy(),
                note.getTitle(), note.getContent(), note.getTags(),
                note.getVersion(), note.getCreatedAt(), note.getUpdatedAt()
        );
    }
}