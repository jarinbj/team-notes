package com.testgorillabluestaq.team_notes.controller;

import com.testgorillabluestaq.team_notes.dto.AddMemberRequest;
import com.testgorillabluestaq.team_notes.dto.CreateTeamRequest;
import com.testgorillabluestaq.team_notes.dto.TeamMemberResponse;
import com.testgorillabluestaq.team_notes.dto.TeamResponse;
import com.testgorillabluestaq.team_notes.service.TeamService;
import com.testgorillabluestaq.team_notes.service.UserAuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/teams")
public class TeamController {
    private final TeamService teamService;
    private final UserAuthService authService;

    public TeamController(TeamService teamService, UserAuthService authService) {
        this.teamService = teamService;
        this.authService = authService;
    }

    @GetMapping
    public List<TeamResponse> listMyTeams(@RequestHeader("X-User-Id") Long userId) {
        return teamService.listTeamsForUser(authService.requireUser(userId));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeamResponse createTeam(
            @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody CreateTeamRequest request) {
        return teamService.createTeam(authService.requireUser(userId), request);
    }

    @PostMapping("/{teamId}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addMember(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long teamId,
            @Valid @RequestBody AddMemberRequest request) {
        teamService.addMember(authService.requireUser(userId), teamId, request);
    }

    @GetMapping("/{teamId}/members")
    public List<TeamMemberResponse> listMembers(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long teamId) {
        return teamService.listMembers(authService.requireUser(userId), teamId);
    }
}