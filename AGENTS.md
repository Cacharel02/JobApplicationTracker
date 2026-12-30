# AGENTS.md

## Project

Single-module Spring Boot 4.1 REST API (Java 21, Maven) for tracking job applications.
PostgreSQL + Flyway, stateless JWT auth. Code lives under
`src/main/java/com/benjamin/JobApplicationTracker`; entrypoint is
`JobApplicationTrackerApplication`.

## Commands

Run from the repository root (Windows; use `./mvnw` on Unix/macOS):

```powershell
.\mvnw.cmd compile
.\mvnw.cmd test
.\mvnw.cmd test "-Dtest=JobApplicationTrackerApplicationTests"
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

- The `dev` profile inserts the seed data at startup.
- There is no lint or formatter; `test` is the full verification step.

## Rules for the agent

Always:
- Keep changes small and focused, on the current branch only.
- Run `compile` after changing code, and list the changed files at the end.
- Reply to the user in French. Code, identifiers, comments, and commit
  messages are in English.
- When calling the `testeur` subagent, pass only the user's
  request and the spec path. Do not describe the existing code
  or suggest expected results.

Ask first:
- Adding or upgrading a dependency.
- Deleting a file.
- Adding a database migration.

Never:
- Commit, push, or change Git state. Git is read-only (`status`, `diff`,
  `log`, `show`): the user commits and pushes.
- Read, print, or modify `.env`, or write secrets (JWT key, passwords, API
  keys) in code, config, logs, or this file.
- Run destructive database commands (`DROP`, `TRUNCATE`, `DELETE` without
  `WHERE`).
- Create or modify test files, unless you are the `testeur` subagent.
- Modify `AGENTS.md`, `opencode.json`, or anything in `.opencode/`. If a rule
  looks wrong, outdated, or missing, suggest the change to the user instead.

## Environment

- `.env` (or the environment) must define `JWT_SECRET` as Base64 of at least
  32 bytes. It is loaded relative to the working directory, so run Maven from
  the repository root; otherwise startup fails on the unresolved `jwt.secret`.
- PostgreSQL must be running before the app or the tests:
  `localhost:5432/job_tracker`, user `job_tracker_user`.
- Tests start the full `@SpringBootTest` context against this local development
  database and run Flyway. H2 is on the classpath but unused. Tests must never
  delete or truncate existing data, and must leave no data behind.

## Database

- `spring.jpa.hibernate.ddl-auto=validate`: migrations in
  `src/main/resources/db/migration` are the only schema source.
- Add a new `V{n}__*.sql`; never edit an applied migration.
- Table names are not uniform: `users` (plural) but `company` and `position`
  (singular).

## Architecture

- Layering: `controller` -> `I*Service` + `service/impl/*ServiceImpl` ->
  `repository`.
- DTOs are Lombok `@Data` classes in `dto` (`AuthResponse` is the one record).
  Mappers are static methods in `mapper`.
- Entities extend `BaseEntity` (`id`, `created_at`, `updated_at`).
- Use Boot 4 starter names (`spring-boot-starter-webmvc`,
  `spring-boot-starter-flyway`, etc.).

## Security and ownership

- `/auth/**` is public, `/admin/**` requires `ROLE_ADMIN`, and every other
  route requires a valid JWT.
- Per-user isolation: controllers read the owner from
  `@AuthenticationPrincipal SecurityUser` and pass `userId` to services;
  repository methods combine the resource id or name with `userId`. Never take
  an owner id from the request.
- Ownership chain: `Position` -> `Company` -> `User`.
- Roles are `ROLE_ADMIN` and `ROLE_SIMPLE_USER` (not `ROLE_USER`).
- Registration creates `PENDING` users, who cannot log in until an admin calls
  `/admin/validate/{email}`. Only `APPROVED` users are enabled.

## API conventions

- REST routes: plural nouns, the HTTP method gives the action. Filters use
  `@RequestParam`, identification uses `@PathVariable`.
- Never return JPA entities; return DTOs.
- Response DTOs may expose the id of the resource they represent, never a
  foreign key or owner id (`userId`, `positionId`).
- Request DTOs may carry resource ids in the body, never an owner id
  (`userId`). Never trust such an id: check that the resource belongs to the
  authenticated user.
- Business exceptions extend `RuntimeException` and are translated in
  `GlobalExceptionHandler`:

| Status | Case |
| --- | --- |
| 401 | Bad credentials |
| 403 | Pending or banned account |
| 404 | Not found, or resource of another user (never 403) |
| 409 | Duplicate |