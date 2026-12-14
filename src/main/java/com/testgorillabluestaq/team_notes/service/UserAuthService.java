package com.testgorillabluestaq.team_notes.service;

import com.testgorillabluestaq.team_notes.exception.UnauthorizedException;
import com.testgorillabluestaq.team_notes.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserAuthService {
    private final UserRepository userRepository;

    public UserAuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Long requireUser(Long userId) {
        if (userId == null || !userRepository.existsById(userId)) {
            throw new UnauthorizedException("Invalid or unknown X-User-Id: " + userId);
        }
        return userId;
    }
}