package com.testgorillabluestaq.team_notes;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class TeamControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    void createTeam_addsCreatorAsAdmin_andRejectsCaseInsensitiveDuplicate() throws Exception {
        String body = """
                {"name": "Security"}
                """;

        String created = mockMvc.perform(post("/api/v1/teams")
                        .header("X-User-Id", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Security"))
                .andReturn().getResponse().getContentAsString();
        Integer teamId = JsonPath.read(created, "$.id");

        // Creator (Alice) is automatically listed as ADMIN
        mockMvc.perform(get("/api/v1/teams/" + teamId + "/members").header("X-User-Id", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].role").value("ADMIN"));

        // Duplicate name (case-insensitive) -> 409 Conflict
        String duplicate = """
                {"name": "security"}
                """;
        mockMvc.perform(post("/api/v1/teams")
                        .header("X-User-Id", 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicate))
                .andExpect(status().isConflict());
    }

    @Test
    void addMember_adminSucceeds_nonAdminForbidden_duplicateConflict() throws Exception {
        // Bob (2, MEMBER on Team 1) cannot add Charlie (3) -> 403
        String addCharlie = """
                {"userId": 3, "role": "MEMBER"}
                """;
        mockMvc.perform(post("/api/v1/teams/1/members")
                        .header("X-User-Id", 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addCharlie))
                .andExpect(status().isForbidden());

        // Alice (1, ADMIN on Team 1) adds Charlie (3) -> 204
        mockMvc.perform(post("/api/v1/teams/1/members")
                        .header("X-User-Id", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addCharlie))
                .andExpect(status().isNoContent());

        // Adding Charlie again -> 409 Conflict
        mockMvc.perform(post("/api/v1/teams/1/members")
                        .header("X-User-Id", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addCharlie))
                .andExpect(status().isConflict());

        // Charlie can now read Team 1's notes
        mockMvc.perform(get("/api/v1/notes/1").header("X-User-Id", 3))
                .andExpect(status().isOk());
    }

    @Test
    void listMembers_nonMemberForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/teams/2/members").header("X-User-Id", 1))
                .andExpect(status().isForbidden());
    }

    @Test
    void addMember_invalidRole_returns400_andListMembersReturnsFlatDto() throws Exception {
        String invalidRole = """
            {"userId": 3, "role": "SUPERADMIN"}
            """;
        mockMvc.perform(post("/api/v1/teams/1/members")
                        .header("X-User-Id", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRole))
                .andExpect(status().isBadRequest());

        // Confirm flat TeamMemberResponse structure (userId at top level, not nested under id)
        mockMvc.perform(get("/api/v1/teams/1/members").header("X-User-Id", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].teamId").value(1))
                .andExpect(jsonPath("$[0].userId").exists());
    }
}