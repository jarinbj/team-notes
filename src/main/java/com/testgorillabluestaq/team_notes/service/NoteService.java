// service/NoteService.java
package com.testgorillabluestaq.team_notes.service;

import com.testgorillabluestaq.team_notes.repository.NoteRepository;
import com.testgorillabluestaq.team_notes.repository.TeamMemberRepository;
import org.springframework.stereotype.Service;

@Service
public class NoteService {
    private final NoteRepository noteRepository;
    private final TeamMemberRepository teamMemberRepository;

    public NoteService(NoteRepository noteRepository, TeamMemberRepository teamMemberRepository) {
        this.noteRepository = noteRepository;
        this.teamMemberRepository = teamMemberRepository;
    }

    // TODO: listNotes, getNote, createNote, updateNote, deleteNote
}