// dto/TeamResponse.java
package com.testgorillabluestaq.team_notes.dto;
import com.testgorillabluestaq.team_notes.domain.Team;
import java.time.Instant;
public record TeamResponse(Long id, String name, Instant createdAt) {
    public static TeamResponse from(Team team) {
        return new TeamResponse(team.getId(), team.getName(), team.getCreatedAt());
    }
}