package com.testgorillabluestaq.team_notes.service;

import com.testgorillabluestaq.team_notes.domain.Note;
import com.testgorillabluestaq.team_notes.domain.TeamMember;
import com.testgorillabluestaq.team_notes.domain.TeamMemberId;
import com.testgorillabluestaq.team_notes.dto.CreateNoteRequest;
import com.testgorillabluestaq.team_notes.dto.NoteResponse;
import com.testgorillabluestaq.team_notes.dto.UpdateNoteRequest;
import com.testgorillabluestaq.team_notes.exception.ConflictException;
import com.testgorillabluestaq.team_notes.exception.ForbiddenException;
import com.testgorillabluestaq.team_notes.exception.NotFoundException;
import com.testgorillabluestaq.team_notes.repository.NoteRepository;
import com.testgorillabluestaq.team_notes.repository.TeamMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class NoteService {
    private final NoteRepository noteRepository;
    private final TeamMemberRepository teamMemberRepository;

    public NoteService(NoteRepository noteRepository, TeamMemberRepository teamMemberRepository) {
        this.noteRepository = noteRepository;
        this.teamMemberRepository = teamMemberRepository;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> listNotes(Long userId, Long teamId, String query) {
        List<Long> teams;
        if (teamId != null) {
            if (!teamMemberRepository.existsByIdTeamIdAndIdUserId(teamId, userId)) {
                throw new ForbiddenException("User is not a member of this team");
            }
            teams = List.of(teamId);
        } else {
            List<Long> list = new ArrayList<>();
            for (TeamMember m : teamMemberRepository.findAllByIdUserId(userId)) {
                Long id = m.getId().getTeamId();
                list.add(id);
            }
            teams = list;
        }
        if (teams.isEmpty()) {
            return List.of();
        }

        String normalizedQuery = normalizeBlankToNull(query);

        List<NoteResponse> list = new ArrayList<>();
        for (Note note : noteRepository.searchAccessible(teams, normalizedQuery)) {
            NoteResponse from = NoteResponse.from(note);
            list.add(from);
        }
        return list;
    }

    @Transactional(readOnly = true)
    public NoteResponse getNote(Long userId, Long noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new NotFoundException("Note not found: " + noteId));

        if (!teamMemberRepository.existsByIdTeamIdAndIdUserId(note.getTeamId(), userId)) {
            throw new ForbiddenException("You do not have access to this note");
        }

        return NoteResponse.from(note);
    }

    @Transactional
    public NoteResponse createNote(Long userId, CreateNoteRequest request) {
        if (!teamMemberRepository.existsByIdTeamIdAndIdUserId(request.teamId(), userId)) {
            throw new ForbiddenException("User is not part of this team");
        }

        String normalizedTags = normalizeBlankToNull(request.tags());

        Note saved = noteRepository.save(
                new Note(request.teamId(), userId, request.title().trim(), request.content().trim(), normalizedTags)
        );

        return NoteResponse.from(saved);
    }

    @Transactional
    public NoteResponse updateNote(Long userId, Long noteId, UpdateNoteRequest request) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new NotFoundException("Note not found: " + noteId));

        if (!teamMemberRepository.existsByIdTeamIdAndIdUserId(note.getTeamId(), userId)) {
            throw new ForbiddenException("User does not have access to this note");
        }

        if (!Objects.equals(note.getVersion(), request.version())) {
            throw new ConflictException(
                    "Note version mismatch (expected " + note.getVersion() + ", got " + request.version() + "). Fetch the latest version and retry.");
        }

        String normalizedTags = normalizeBlankToNull(request.tags());

        note.update(request.title().trim(), request.content().trim(), normalizedTags, userId);

        Note updatedNote = noteRepository.saveAndFlush(note);

        return NoteResponse.from(updatedNote);
    }

    @Transactional
    public void deleteNote(Long userId, Long noteId) {
        Note note = noteRepository.findById(noteId)
                .orElseThrow(() -> new NotFoundException("Note not found: " + noteId));

        TeamMember member = teamMemberRepository
                .findById(new TeamMemberId(note.getTeamId(), userId))
                .orElseThrow(() -> new ForbiddenException("You are not a member of team " + note.getTeamId()));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(member.getRole());

        if (!isAdmin && !Objects.equals(userId, note.getAuthorId())) {
            throw new ForbiddenException("User does not have permission to delete this note");
        }

        noteRepository.delete(note);
    }

    private String normalizeBlankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}