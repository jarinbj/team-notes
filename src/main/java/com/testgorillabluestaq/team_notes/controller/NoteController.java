// controller/NoteController.java
package com.testgorillabluestaq.team_notes.controller;

import com.testgorillabluestaq.team_notes.service.NoteService;
import com.testgorillabluestaq.team_notes.service.UserAuthService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notes")
public class NoteController {
    private final NoteService noteService;
    private final UserAuthService authService;

    public NoteController(NoteService noteService, UserAuthService authService) {
        this.noteService = noteService;
        this.authService = authService;
    }

    // TODO: GET /, GET /{id}, POST /, PUT /{id}, DELETE /{id}
}