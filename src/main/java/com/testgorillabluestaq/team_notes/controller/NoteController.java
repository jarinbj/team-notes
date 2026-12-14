package com.testgorillabluestaq.team_notes.controller;

import com.testgorillabluestaq.team_notes.dto.CreateNoteRequest;
import com.testgorillabluestaq.team_notes.dto.NoteResponse;
import com.testgorillabluestaq.team_notes.dto.UpdateNoteRequest;
import com.testgorillabluestaq.team_notes.service.NoteService;
import com.testgorillabluestaq.team_notes.service.UserAuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/notes")
public class NoteController {
    private final NoteService noteService;
    private final UserAuthService authService;

    public NoteController(NoteService noteService, UserAuthService authService) {
        this.noteService = noteService;
        this.authService = authService;
    }

    @GetMapping
    public List<NoteResponse> listNotes(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) String q) {
        return noteService.listNotes(authService.requireUser(userId), teamId, q);
    }

    @GetMapping("/{noteId}")
    public NoteResponse getNote(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long noteId) {
        return noteService.getNote(authService.requireUser(userId), noteId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteResponse createNote(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody CreateNoteRequest request) {
        return noteService.createNote(authService.requireUser(userId), request);
    }

    @PutMapping("/{noteId}")
    public NoteResponse updateNote(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long noteId,
            @Valid @RequestBody UpdateNoteRequest request) {
        return noteService.updateNote(authService.requireUser(userId), noteId, request);
    }

    @DeleteMapping("/{noteId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNote(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long noteId) {
        noteService.deleteNote(authService.requireUser(userId), noteId);
    }
}