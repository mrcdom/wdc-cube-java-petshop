# 0003. PostgreSQL only

- **Date:** 2026-12-26
- **Status:** Accepted

## Context

The TypeScript pet shop's schema relies on PostgreSQL:
- `jsonb` columns;
- trigram indexes;
- generated columns over a folding function, for the search;
- triggers.

The framework's Store runs on H2 and PostgreSQL.

## Decision

- The pet shop runs on **PostgreSQL** only (19 in development, `compose.yaml`). The server refuses another
  `database.url`.
- The schema changes by recorded migrations (`framework-migration`, `DBCreate.migrations()`).
- The jOOQ classes are generated from a PostgreSQL database.
- The tests that need a database make one of their own on a PostgreSQL server and drop it at the end. They are never
  skipped: without a server they fail, and say how to start one.

## Consequences

- `mvn test` needs a PostgreSQL server (`docker compose up -d db`, or `PETSHOP_TEST_PG_URL`).
- No SQL has to fit two dialects.

## Alternatives considered

- **H2 and PostgreSQL, as the Store does.** This would mean a schema without what makes the pet shop's searches fast,
  or two schemas.
