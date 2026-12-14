// dto/CreateTeamRequest.java
package com.testgorillabluestaq.team_notes.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record CreateTeamRequest(@NotBlank @Size(max = 150) String name) {}