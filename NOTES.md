# Project notes

_Last updated: 2026-12-21_

Progress tracker for the Job Application Tracker API. Source of truth for the
user stories (US) is the product backlog (priorities: High, Medium, Low).
Stable rules and conventions are in `AGENTS.md`, not here.

## Done

| US | Story | Priority |
|---|---|---|
| US1 | Register with email and password | High |
| US2 | Admin validates a new account | High |
| US3 | Login with email and password (JWT) | High |
| US4 | Admin bans a user | Medium |
| US5 | Create a company | High |
| US6 | View, update, delete my companies | High |
| US7 | Create a position attached to a company | High |
| US8 | View, update, delete my positions | High |
| US9 | Create a contact attached to a company | Medium |
| US10 | View, update, delete my contacts | Medium |
| US11 | Create an application linked to an existing position | High |
| US12 | Change the state of an application | High |

## In progress

_Maintained by the agent. Keep only the task(s) currently being worked on._

**Rules for the agent:**

- When starting a user story, add it here (US id, title, branch name) before
  writing code.
- Update the checklist as steps are completed, so the next session can resume
  from the exact step.
- When the story is finished and its tests pass, move it to the **Done** table
  and remove it from this section. Do not mark it done without the user's
  confirmation.
- Note any blocker or open question here instead of guessing.

**Current task:** Refonte du cycle de vie de la candidature (sans id d'US, à la demande de l'utilisateur)
**Branch:** feature/contact-candidature
**Checklist:**
- [x] Schéma replié dans les migrations de création : `publication_channel` dans V3, `application_channel` dans V4, `city` dans V5
- [x] `ApplicationState` réduit à `TO_SEND` et `SENT`
- [x] Entités `Position` (face inverse + canal de publication) et `Application` (canal de candidature)
- [x] DTOs et mappers (`id` ajouté à `ApplicationDto`)
- [x] Repositories (fetch de la candidature pour éviter le N+1)
- [x] Services (création, changement d'état, suppressions avec garde)
- [x] Exceptions 409 et handler
- [x] Controller `DELETE /applications/{id}` et `POST` renvoyant l'`ApplicationDto`
- [x] `.\mvnw.cmd compile`
- [x] Recréer la base de zéro (V1–V5) et démarrer l'app : Flyway + `validate` OK
- [x] Phase 2 : données de seed pour les vérifications manuelles
- [x] Profil `dev` pour le seed (runner Java, pas de fichier `application-dev.yaml`)
- [x] `.\mvnw.cmd test` (1 test `contextLoads`, BUILD SUCCESS ; profil `dev` inactif)
- [ ] Vérifications manuelles Postman (après la phase 2)
**Blockers / questions:** base recréée (V1–V5, `validate` OK) et seed vérifié avec le profil `dev` (5 users, 3 companies, 5 positions, 2 applications, 3 contacts ; garde idempotente confirmée au 2ᵉ lancement) ; `mvnw test` passe. Restent les vérifications Postman, à la demande de l'utilisateur.

<!-- Template to copy when starting a story:
**Current task:** US11 - Create an application linked to an existing position
**Branch:** feature/us11-create-application
**Checklist:**
- [ ] Flyway migration (`V{n}__create_application_table.sql`)
- [ ] Entity `Application`
- [ ] Repository (queries filtered by user id)
- [ ] DTOs and mapper
- [ ] Service (ownership check through position -> company -> user)
- [ ] Controller and route
- [ ] Tests, including isolation between users
- [ ] Manual check with Postman
**Blockers / questions:** none
-->

## Remaining, in the order to follow

Work through priorities in order: High, then Medium, then Low.

### High

_None remaining._

### Medium

| US | Story | Notes |
|---|---|---|
| US13 | Link one or more contacts to an application | Needs US9 and US11. Link table between application and contact |
| US14 | Filter my applications by state | Use `@RequestParam` on `GET /applications` |
| US16 | Swagger documentation | springdoc dependency; routes under `/swagger-ui/**` and `/v3/api-docs/**` are already public in `SecurityConfig` |

### Low

| US | Story | Notes |
|---|---|---|
| US15 | Simple statistics (count by state, response rate) | After the application features are stable |
| US17 | Dockerize the application | Last; Docker for the database was abandoned earlier, native PostgreSQL is used |

## Decisions

- No hard delete of users for now: bans go through the user status.
- Positions inherit ownership through their company.
- Every query is filtered by the authenticated user; another user's resource
  returns 404.
- Read DTOs expose the id of the resource they represent so the client can target
  update/delete routes; owner and foreign-key ids are never exposed nor accepted
  from request data.
- The nested company in read DTOs is a plain string (company name), not a
  `CompanyDto`.
- `PUT /contacts/{id}` replaces all mutable contact fields; the company of a
  contact cannot be changed through this route.
- A `Position` has no stored state: its lifecycle is derived from its
  application (no application, `TO_SEND` = draft, `SENT` = sent).
- `ApplicationState` is limited to `TO_SEND` and `SENT` for now. The only
  transition is `TO_SEND -> SENT`, and `date` is set when the application is
  sent.
- Channels are separate: `publicationChannel` on `Position` (where the offer was
  published) and `applicationChannel` on `Application` (how the user applied).
- `ApplicationDto` exposes its `id` and keeps a snapshot of the position fields
  for now (title, description, location, company name).
- An application can only be deleted in `TO_SEND` (409 otherwise); the position
  then has no application again.
- Deleting a position cascades to its application, except when the application
  is `SENT`: the deletion is refused with 409 so a sent application cannot
  disappear through the position.
- Schema evolution policy for now: while the schema is not frozen on a deployed
  environment, in-progress changes are folded into the creation migrations
  (V1-V5) and the local database is recreated. A new `Vn` migration is only added
  once the schema is frozen; this keeps checksums consistent everywhere the
  migrations already ran.
- Both sides of the `Position`/`Application` association are kept in sync in
  memory (`position.setApplication(...)` on create, `setApplication(null)` on
  delete) even though `Application` owns the foreign key: it keeps
  `PositionResponse` correct if it is built in the same persistence context, at
  no SQL cost.
- Seed data is an `ApplicationRunner` gated by the `dev` profile; no
  `application-dev.yaml` for now, the credentials are declared as placeholders
  in `application.yaml`, read from `.env` and encoded at runtime. A global
  `userRepository.count() > 0` guard makes the seed a no-op on a non-empty
  database, so recreating the database is the way to reseed.

## Known issues

- Tests run against the development database (no isolated test setup yet).
  Do not write tests that delete existing data.
- No integration tests yet for isolation between users.
- A database created before this refactor still holds the old application states
  (`INTERVIEW`, `REJECTED`, `ACCEPTED`, `ARCHIVED`), which the reduced enum can
  no longer hydrate. Not handled here (the local database is recreated); any
  future environment with data needs an `UPDATE` normalization first.

## Last session

- Done: business refactor of the application lifecycle on
  `feature/contact-candidature`: `ApplicationState` reduced to
  `TO_SEND`/`SENT`, `PositionResponse` embeds the optional application,
  `DELETE /applications/{id}` with a `TO_SEND` guard, position deletion guarded
  when the application is `SENT`, channels split into `publicationChannel` /
  `applicationChannel`. `compile` passes.
- Schema cleanup: the pending V7 and V6 were folded into the creation migrations
  (`publication_channel` in V3, `application_channel` in V4, `city` in V5) and
  both files were deleted, because the local database is dropped and recreated
  from scratch. No data migration is needed.
- Stopped at: database recreated, V1-V5 applied by starting the app; Hibernate
  `validate` passed, so the schema matches the entities. Tests not run yet.
  Code reviewed by the user.
- Committed and pushed on `feature/contact-candidature` as `b0dbf71`
  ("position & application business changes"); working tree clean and in sync
  with origin.
- Phase 2: added `SeedDataRunner` (`@Profile("dev")`) with a global guard, seed
  placeholders in `application.yaml`, and README documentation. The `dev`
  profile is introduced here; no dev/qa split yet.
- Verified: starting with `dev` created 5 users, 3 companies, 5 positions,
  2 applications (`TO_SEND` and `SENT`) and 3 contacts; a second start was a
  no-op (only the `count(*)` query). `.\mvnw.cmd test` passes with the profile
  inactive. The first two startup attempts failed because ports 8080 and 8081
  were busy, so the verification run used `SPRING_MAIN_WEB_APPLICATION_TYPE=none`.
- Next: manual Postman checks, then move the task to Done with the user's
  confirmation.
- Check first on resume: `git status`, `git diff`, database running, `.env` present
