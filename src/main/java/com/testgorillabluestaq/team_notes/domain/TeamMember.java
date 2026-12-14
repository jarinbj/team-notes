package com.testgorillabluestaq.team_notes.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "team_members")
public class TeamMember {
    @EmbeddedId
    private TeamMemberId id;

    @Column(nullable = false, length = 20)
    private String role = "MEMBER";

    @Column(name = "joined_at", nullable = false, updatable = false)
    private Instant joinedAt = Instant.now();

    protected TeamMember() {}

    public TeamMember(Long teamId, Long userId, String role) {
        this.id = new TeamMemberId(teamId, userId);
        this.role = role;
    }

    public TeamMemberId getId() { return id; }
    public String getRole() { return role; }
    public Instant getJoinedAt() { return joinedAt; }
}