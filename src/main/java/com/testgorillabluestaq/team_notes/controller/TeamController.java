// controller/TeamController.java
package com.testgorillabluestaq.team_notes.controller;

import com.testgorillabluestaq.team_notes.service.TeamService;
import com.testgorillabluestaq.team_notes.service.UserAuthService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/teams")
public class TeamController {
    private final TeamService teamService;
    private final UserAuthService authService;

    public TeamController(TeamService teamService, UserAuthService authService) {
        this.teamService = teamService;
        this.authService = authService;
    }

    // TODO: GET /, POST /, POST /{teamId}/members
}