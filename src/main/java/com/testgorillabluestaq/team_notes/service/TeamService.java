// service/TeamService.java
package com.testgorillabluestaq.team_notes.service;

import com.testgorillabluestaq.team_notes.repository.TeamMemberRepository;
import com.testgorillabluestaq.team_notes.repository.TeamRepository;
import com.testgorillabluestaq.team_notes.repository.UserRepository;
import org.springframework.stereotype.Service;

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

    // TODO: listTeamsForUser, createTeam, addMember
}