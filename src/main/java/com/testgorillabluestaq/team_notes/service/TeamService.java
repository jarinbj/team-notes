package com.testgorillabluestaq.team_notes.service;

import com.testgorillabluestaq.team_notes.domain.Team;
import com.testgorillabluestaq.team_notes.domain.TeamMember;
import com.testgorillabluestaq.team_notes.domain.TeamMemberId;
import com.testgorillabluestaq.team_notes.dto.AddMemberRequest;
import com.testgorillabluestaq.team_notes.dto.CreateTeamRequest;
import com.testgorillabluestaq.team_notes.dto.TeamMemberResponse;
import com.testgorillabluestaq.team_notes.dto.TeamResponse;
import com.testgorillabluestaq.team_notes.exception.BadRequestException;
import com.testgorillabluestaq.team_notes.exception.ConflictException;
import com.testgorillabluestaq.team_notes.exception.ForbiddenException;
import com.testgorillabluestaq.team_notes.exception.NotFoundException;
import com.testgorillabluestaq.team_notes.repository.TeamMemberRepository;
import com.testgorillabluestaq.team_notes.repository.TeamRepository;
import com.testgorillabluestaq.team_notes.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class TeamService {
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final UserRepository userRepository;

    public TeamService(TeamRepository teamRepository,
                       TeamMemberRepository teamMemberRepository,
                       UserRepository userRepository) {
        this.teamRepository = teamRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<TeamResponse> listTeamsForUser(Long userId) {
        List<Long> teamIds = new ArrayList<>();
        for (TeamMember member : teamMemberRepository.findAllByIdUserId(userId)) {
            teamIds.add(member.getId().getTeamId());
        }

        if (teamIds.isEmpty()) {
            return List.of();
        }

        List<TeamResponse> responses = new ArrayList<>();
        for (Team team : teamRepository.findAllById(teamIds)) {
            responses.add(TeamResponse.from(team));
        }
        return responses;
    }

    @Transactional
    public TeamResponse createTeam(Long userId, CreateTeamRequest request) {
        String normalizedName = request.name().trim();
        if (teamRepository.existsByNameIgnoreCase(normalizedName)) {
            throw new ConflictException("Team already exists: " + normalizedName);
        }

        Team saved = teamRepository.save(new Team(normalizedName));
        teamMemberRepository.save(new TeamMember(saved.getId(), userId, "ADMIN"));
        return TeamResponse.from(saved);
    }

    @Transactional
    public void addMember(Long requesterId, Long teamId, AddMemberRequest request) {
        if (!teamRepository.existsById(teamId)) {
            throw new NotFoundException("Team not found: " + teamId);
        }

        TeamMember requester = teamMemberRepository.findById(new TeamMemberId(teamId, requesterId))
                .orElseThrow(() -> new ForbiddenException("You are not a member of team " + teamId));

        boolean isAdmin = "ADMIN".equalsIgnoreCase(requester.getRole());
        if (!isAdmin) {
            throw new ForbiddenException("Only team admins can add members");
        }

        if (!userRepository.existsById(request.userId())) {
            throw new NotFoundException("User not found: " + request.userId());
        }

        if (teamMemberRepository.existsByIdTeamIdAndIdUserId(teamId, request.userId())) {
            throw new ConflictException("User " + request.userId() + " is already in team " + teamId);
        }

        String role;
        if (request.role() == null || request.role().isBlank()) {
            role = "MEMBER";
        } else {
            role = request.role().trim().toUpperCase();
        }

        if (!role.equals("ADMIN") && !role.equals("MEMBER")) {
            throw new BadRequestException("Invalid role '" + request.role() + "'. Allowed values are ADMIN or MEMBER.");
        }

        teamMemberRepository.save(new TeamMember(teamId, request.userId(), role));
    }

    @Transactional(readOnly = true)
    public List<TeamMemberResponse> listMembers(Long requesterId, Long teamId) {
        if (!teamMemberRepository.existsByIdTeamIdAndIdUserId(teamId, requesterId)) {
            throw new ForbiddenException("You are not a member of team " + teamId);
        }

        List<TeamMemberResponse> responses = new ArrayList<>();
        for (TeamMember member : teamMemberRepository.findAllByIdTeamId(teamId)) {
            responses.add(TeamMemberResponse.from(member));
        }
        return responses;
    }
}