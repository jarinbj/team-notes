package com.testgorillabluestaq.team_notes.dto;

import com.testgorillabluestaq.team_notes.domain.TeamMember;
import java.time.Instant;

public record TeamMemberResponse(
        Long teamId,
        Long userId,
        String role,
        Instant joinedAt
) {
    public static TeamMemberResponse from(TeamMember member) {
        return new TeamMemberResponse(
                member.getId().getTeamId(),
                member.getId().getUserId(),
                member.getRole(),
                member.getJoinedAt()
        );
    }
}