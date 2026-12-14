package com.testgorillabluestaq.team_notes.repository;

import com.testgorillabluestaq.team_notes.domain.Team;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeamRepository extends JpaRepository<Team, Long> {
    boolean existsByNameIgnoreCase(String name);
}