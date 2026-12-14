package com.testgorillabluestaq.team_notes.repository;

import com.testgorillabluestaq.team_notes.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {}