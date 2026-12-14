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

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class NoteControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    // --- Auth edge cases ---

    @Test
    void listNotes_missingUserHeader_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/notes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail", containsString("X-User-Id")));
    }

    @Test
    void listNotes_unknownUserHeader_returns401() throws Exception {
        mockMvc.perform(get("/api/v1/notes").header("X-User-Id", 999))
                .andExpect(status().isUnauthorized());
    }

    // --- Listing, team isolation, and search ---

    @Test
    void listNotes_scopedToUsersTeams() throws Exception {
        // Alice (1) is only on Platform (Team 1)
        mockMvc.perform(get("/api/v1/notes").header("X-User-Id", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].teamId").value(1));

        // Bob (2) is on both Platform (1) and Data (2)
        mockMvc.perform(get("/api/v1/notes").header("X-User-Id", 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    void listNotes_filterByTeamId_enforcesMembership() throws Exception {
        // Bob (2) can filter to Team 2
        mockMvc.perform(get("/api/v1/notes").header("X-User-Id", 2).param("teamId", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("ETL Backfill Notes"));

        // Alice (1) is not on Team 2 -> 403
        mockMvc.perform(get("/api/v1/notes").header("X-User-Id", 1).param("teamId", "2"))
                .andExpect(status().isForbidden());
    }

    @Test
    void listNotes_searchMatchesTitleContentOrTagsCaseInsensitively() throws Exception {
        // Matches tag "ops,release" on Team 1
        mockMvc.perform(get("/api/v1/notes").header("X-User-Id", 2).param("q", "RELEASE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Deployment Checklist"));

        // Alice searches for "ETL" (Team 2) -> empty list, never leaks Team 2 note
        mockMvc.perform(get("/api/v1/notes").header("X-User-Id", 1).param("q", "ETL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    // --- Single note read ---

    @Test
    void getNote_memberAllowed_nonMemberForbidden_missingNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/notes/1").header("X-User-Id", 2))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Deployment Checklist"));

        // Charlie (3) is only on Team 2 -> 403 on Team 1 note
        mockMvc.perform(get("/api/v1/notes/1").header("X-User-Id", 3))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/notes/9999").header("X-User-Id", 1))
                .andExpect(status().isNotFound());
    }

    // --- Create & validation ---

    @Test
    void createNote_trimsInputAndStartsAtVersionZero() throws Exception {
        String body = """
                {
                  "teamId": 1,
                  "title": "  Runbook Update  ",
                  "content": "  Check H2 console before demo.  ",
                  "tags": "   "
                }
                """;

        mockMvc.perform(post("/api/v1/notes")
                        .header("X-User-Id", 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Runbook Update"))
                .andExpect(jsonPath("$.content").value("Check H2 console before demo."))
                .andExpect(jsonPath("$.tags").doesNotExist())
                .andExpect(jsonPath("$.authorId").value(2))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void createNote_nonMemberForbidden_andBlankFieldsBadRequest() throws Exception {
        String unauthorizedTeam = """
                {"teamId": 2, "title": "Sneaky", "content": "Not my team"}
                """;
        mockMvc.perform(post("/api/v1/notes")
                        .header("X-User-Id", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(unauthorizedTeam))
                .andExpect(status().isForbidden());

        String invalidBody = """
                {"teamId": 1, "title": "   ", "content": ""}
                """;
        mockMvc.perform(post("/api/v1/notes")
                        .header("X-User-Id", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }

    // --- Update & Optimistic Locking ---

    @Test
    void updateNote_incrementsVersion_andRejectsStaleVersionWith409() throws Exception {
        // Bob (2) updates Alice's Team 1 note with current version 0 -> succeeds, version becomes 1
        String validUpdate = """
                {
                  "title": "Deployment Checklist v2",
                  "content": "Added rollback verification step.",
                  "tags": "ops,release,rollback",
                  "version": 0
                }
                """;

        mockMvc.perform(put("/api/v1/notes/1")
                        .header("X-User-Id", 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validUpdate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.updatedBy").value(2));

        // Alice (1) submits a stale edit still carrying version 0 -> 409 Conflict
        String staleUpdate = """
                {
                  "title": "Stale Overwrite Attempt",
                  "content": "Should not overwrite Bob's edit.",
                  "tags": "ops",
                  "version": 0
                }
                """;

        mockMvc.perform(put("/api/v1/notes/1")
                        .header("X-User-Id", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(staleUpdate))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail", containsString("version mismatch")));
    }

    // --- Delete permissions (Author or Team Admin only) ---

    @Test
    void deleteNote_regularMemberCannotDeleteTeammatesNote() throws Exception {
        // Bob (2) is MEMBER on Team 1; Note 1 was authored by Alice (1) -> 403
        mockMvc.perform(delete("/api/v1/notes/1").header("X-User-Id", 2))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteNote_authorCanDeleteOwnNote_andAdminCanDeleteTeammatesNote() throws Exception {
        // Bob (2, MEMBER) creates two notes on Team 1
        String createPayload = """
                {"teamId": 1, "title": "Temp Note", "content": "Draft"}
                """;

        String resp1 = mockMvc.perform(post("/api/v1/notes")
                        .header("X-User-Id", 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer bobNote1Id = JsonPath.read(resp1, "$.id");

        String resp2 = mockMvc.perform(post("/api/v1/notes")
                        .header("X-User-Id", 2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Integer bobNote2Id = JsonPath.read(resp2, "$.id");

        // Bob (author, regular member) deletes his own note -> 204
        mockMvc.perform(delete("/api/v1/notes/" + bobNote1Id).header("X-User-Id", 2))
                .andExpect(status().isNoContent());

        // Alice (Team 1 ADMIN) deletes Bob's second note -> 204
        mockMvc.perform(delete("/api/v1/notes/" + bobNote2Id).header("X-User-Id", 1))
                .andExpect(status().isNoContent());

        // Verify deleted note now returns 404
        mockMvc.perform(get("/api/v1/notes/" + bobNote2Id).header("X-User-Id", 1))
                .andExpect(status().isNotFound());
    }
}