INSERT INTO users (id, username, display_name)
VALUES (1, 'alice', 'Alice Chen'),
       (2, 'bob', 'Bob Rivera'),
       (3, 'charlie', 'Charlie Patel');

INSERT INTO teams (id, name)
VALUES (1, 'Platform'),
       (2, 'Data');

INSERT INTO team_members (team_id, user_id, role)
VALUES (1, 1, 'ADMIN'),
       (1, 2, 'MEMBER'),
       (2, 2, 'MEMBER'),
       (2, 3, 'ADMIN');

INSERT INTO notes (team_id, author_id, updated_by, title, content, tags, version)
VALUES (1, 1, 1, 'Deployment Checklist', 'Verify Flyway migrations and health check before release.', 'ops,release', 0),
       (2, 3, 3, 'ETL Backfill Notes', 'Run nightly job with batch size 500 to avoid lock contention.', 'etl,data', 0);

-- Reset identity sequences past seeded IDs
ALTER TABLE users
    ALTER COLUMN id RESTART WITH 10;
ALTER TABLE teams
    ALTER COLUMN id RESTART WITH 10;
ALTER TABLE notes
    ALTER COLUMN id RESTART WITH 10;