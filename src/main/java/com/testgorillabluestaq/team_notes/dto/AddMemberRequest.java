// dto/AddMemberRequest.java
package com.testgorillabluestaq.team_notes.dto;
import jakarta.validation.constraints.NotNull;
public record AddMemberRequest(@NotNull Long userId, String role) {}