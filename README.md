# Team Notes Service

A RESTful backend service for capturing, searching, and collaborating on notes shared across small teams.

## Tech Stack
- **Java 25** / **Spring Boot 4.2** (Spring Web, Spring Data JPA, Bean Validation)
- **H2** (in-memory, running in `MODE=PostgreSQL`) + **Flyway** migrations
- **JUnit 5** + **Spring MockMvc** integration tests
- **RFC 7807 `ProblemDetail`** for consistent error responses

## Quick Start

### Prerequisites
- **Java 25 (JDK 25)** — verify with `java -version` (install via [Adoptium Temurin](https://adoptium.net/), `brew install openjdk@25`, or `winget install EclipseAdoptium.Temurin.25.JDK`).
- **No Maven or database install required** — the included Maven Wrapper (`./mvnw`) downloads Maven and all dependencies automatically on first run, and the app runs against an embedded in-memory H2 database.

### Run the Service
```bash
# macOS / Linux
./mvnw spring-boot:run

# Windows (PowerShell)
.\mvnw.cmd spring-boot:run
```
*(First run may take 15–30 seconds while dependencies download.)*

The service starts on `http://localhost:8080` and Flyway automatically creates the schema (`V1__init.sql`) and seeds sample data (`V2__seed_data.sql`). Verify it is running:
```bash
curl http://localhost:8080/health
# Expected: {"status":"ok"}
```

*(Optional)* Inspect the live in-memory database at `http://localhost:8080/h2-console` using JDBC URL `jdbc:h2:mem:teamnotes`, user `sa`, and an empty password.

### Run the Tests
```bash
# macOS / Linux
./mvnw clean test

# Windows (PowerShell)
.\mvnw.cmd clean test
```

## Seeded Data & Authentication
Requests identify the caller via the `X-User-Id` header, validated against the `users` table (`401 Unauthorized` if missing or unknown).

| User ID | Username | Teams & Roles |
| --- | --- | --- |
| `1` | `alice` | Platform (`ADMIN`) |
| `2` | `bob` | Platform (`MEMBER`), Data (`MEMBER`) |
| `3` | `charlie` | Data (`ADMIN`) |

- **Note 1** belongs to **Platform** (authored by Alice)
- **Note 2** belongs to **Data** (authored by Charlie)

## API Endpoints

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/health` | Service health check |
| `GET` | `/api/v1/teams` | List teams the caller belongs to |
| `POST` | `/api/v1/teams` | Create a team (caller becomes `ADMIN`) |
| `GET` | `/api/v1/teams/{teamId}/members` | List team members (members only) |
| `POST` | `/api/v1/teams/{teamId}/members` | Add a member to a team (`ADMIN` only) |
| `GET` | `/api/v1/notes?teamId=&q=` | List/search accessible notes (case-insensitive across title, content, tags) |
| `GET` | `/api/v1/notes/{noteId}` | Get a single note (team members only) |
| `POST` | `/api/v1/notes` | Create a note on a team the caller belongs to |
| `PUT` | `/api/v1/notes/{noteId}` | Update a note (requires current `version`) |
| `DELETE` | `/api/v1/notes/{noteId}` | Delete a note (note author or team `ADMIN` only) |

### Example Requests (`curl`)
```bash
# List all notes visible to Bob (both teams)
curl -H "X-User-Id: 2" http://localhost:8080/api/v1/notes

# Search accessible notes by keyword
curl -H "X-User-Id: 2" "http://localhost:8080/api/v1/notes?q=release"

# Create a note on Platform (Team 1)
curl -X POST http://localhost:8080/api/v1/notes \
  -H "X-User-Id: 2" \
  -H "Content-Type: application/json" \
  -d '{"teamId": 1, "title": "On-call Handoff", "content": "No active alerts.", "tags": "ops,handoff"}'

# Update Note 1 with optimistic locking version
curl -X PUT http://localhost:8080/api/v1/notes/1 \
  -H "X-User-Id: 2" \
  -H "Content-Type: application/json" \
  -d '{"title": "Deployment Checklist v2", "content": "Verified Flyway + rollback.", "tags": "ops,release", "version": 0}'
```

## Key Design Choices & Tradeoffs

1. **Team-Owned Notes with Role-Aware Delete Rules**
   - *Choice:* Every note belongs to a single team (`team_id`), and any team member can read or edit it. Deletions are restricted to the note's `author_id` or a team `ADMIN`.
   - *Tradeoff:* Keeps the permission model easy to reason about and fast to query (no complex per-note ACL join tables), while still preventing accidental deletions by non-admin teammates. A user who wants private drafts would currently need a solo team.

2. **Two-Layer Optimistic Locking (`version` Check + JPA `@Version`)**
   - *Choice:* `PUT /api/v1/notes/{id}` requires the caller to pass the note's current `version`. The service explicitly compares `request.version()` against the persisted entity before updating, and Hibernate's `@Version` enforces `WHERE version = ?` at the SQL layer—both returning `409 Conflict` via `ProblemDetail`.
   - *Tradeoff:* Adds one required field to update payloads, but prevents silent lost updates when two teammates edit the same note—both for stale client tabs and simultaneous in-flight requests—without the complexity of real-time collaborative editing.

3. **Zero-Setup H2 (PostgreSQL Mode) + Flyway as Schema Source of Truth**
   - *Choice:* Used in-memory H2 configured with `MODE=PostgreSQL` and `spring.jpa.hibernate.ddl-auto=validate`, with all DDL managed strictly in Flyway migrations.
   - *Tradeoff:* Reviewers can clone and run the service or test suite with a single command and no Docker/database setup, while keeping the schema PostgreSQL-compatible so swapping to Postgres in production is a datasource configuration change. Data does not persist across restarts.

4. **Header-Based Identity (`X-User-Id`) Over Full Auth**
   - *Choice:* Validated a caller-supplied `X-User-Id` header against the `users` table instead of wiring Spring Security + JWT/OIDC.
   - *Tradeoff:* Deliberate scope cut for a timed build so time went into team authorization boundaries, concurrency protection, and integration test coverage. Not suitable for production as-is—in production this would be replaced by OIDC/JWT validation (or an API gateway asserting verified identity claims).

## What I Would Change, Add, or Stop Doing With More Time

- **Stop doing:** Accepting a raw `X-User-Id` header and storing tags as a comma-separated string (`tags VARCHAR(500)`). I would replace the header with Spring Security + OIDC/JWT and normalize tags into a dedicated `note_tags` join table for indexed, exact tag filtering.
- **Change:** Swap H2 for PostgreSQL (moving `V2__seed_data.sql` to a local-only Flyway profile), add pagination (`Pageable`) to `GET /api/v1/notes`, and decide with stakeholders whether cross-team `GET /notes/{id}` should return `404` instead of `403` to avoid leaking resource IDs.
- **Add:**
  - **Note revision history / audit log** (append-only `note_revisions` table) and **soft deletes** so teams can recover accidental changes.
  - **Full-text search** (database full-text indexing or a dedicated search engine) instead of `LIKE '%q%'` scans, which force full-table scans as note volume grows.
  - **OpenAPI / Swagger UI** (`springdoc-openapi`) and a `Dockerfile` for containerized deployment.
  - **Rate limiting and structured logging** with correlation IDs.