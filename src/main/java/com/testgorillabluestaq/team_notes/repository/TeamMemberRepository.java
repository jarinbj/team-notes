package com.testgorillabluestaq.team_notes.repository;

import com.testgorillabluestaq.team_notes.domain.TeamMember;
import com.testgorillabluestaq.team_notes.domain.TeamMemberId;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeamMemberRepository extends JpaRepository<TeamMember, TeamMemberId> {
    boolean existsByIdTeamIdAndIdUserId(Long teamId, Long userId);
    List<TeamMember> findAllByIdUserId(Long userId);
    List<TeamMember> findAllByIdTeamId(Long teamId);
}