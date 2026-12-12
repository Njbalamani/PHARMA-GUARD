# Database

The authoritative schema is defined by JPA entities under `backend/src/main/java/com/pharmaguard/api/domain/` and repositories under `repo/`.

- PostgreSQL 16 is used in Docker Compose.
- H2 is used for local/test profiles.
- Design and relationships: [`docs/DATABASE_DESIGN.md`](../docs/DATABASE_DESIGN.md).

For production, introduce managed migrations (e.g., Flyway/Liquibase) and review indexes, constraints, retention, and encryption.
