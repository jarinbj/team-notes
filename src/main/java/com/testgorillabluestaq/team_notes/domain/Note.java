package com.testgorillabluestaq.team_notes.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notes")
public class Note {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "team_id", nullable = false)
    private Long teamId;

    @Column(name = "author_id", nullable = false, updatable = false)
    private Long authorId;

    @Column(name = "updated_by", nullable = false)
    private Long updatedBy;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(length = 500)
    private String tags;

    @Version
    @Column(nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected Note() {}

    public Note(Long teamId, Long authorId, String title, String content, String tags) {
        this.teamId = teamId;
        this.authorId = authorId;
        this.updatedBy = authorId;
        this.title = title;
        this.content = content;
        this.tags = tags;
    }

    public Long getId() { return id; }
    public Long getTeamId() { return teamId; }
    public Long getAuthorId() { return authorId; }
    public Long getUpdatedBy() { return updatedBy; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getTags() { return tags; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String title, String content, String tags, Long updatedBy) {
        this.title = title;
        this.content = content;
        this.tags = tags;
        this.updatedBy = updatedBy;
        this.updatedAt = Instant.now();
    }
}