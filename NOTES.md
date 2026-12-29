# Project notes

_Last updated: 2026-12-29_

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
| US13 | Link one or more contacts to an application | Medium |
| — | Refonte du cycle de vie de la candidature (sans id d'US, à la demande de l'utilisateur) | — |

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

| US | Story | Notes |
|---|---|---|
| US18 | Unit and integration tests | Isolated test setup, unit and integration tests (including isolation between users); to be handled by a dedicated sub-agent configured later, the AGENTS.md rule on test files stays unchanged for the main agent |

### Medium

| US | Story | Notes |
|---|---|---|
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
- Schema evolution policy: from now on, new features get new `Vn` migrations
  (starting at V6); existing migrations V1-V5 are never folded or recreated.
  (Earlier in-progress changes were folded into V1-V5 before the schema was
  considered stable.)
- Both sides of the `Position`/`Application` association are kept in sync in
  memory (`position.setApplication(...)` on create, `setApplication(null)` on
  delete) even though `Application` owns the foreign key: it keeps
  `PositionResponse` correct if it is built in the same persistence context, at
  no SQL cost.
- `POST /applications/{id}/contacts` takes a raw `List<Long>` of contact ids
  and inserts the missing `(application_id, contact_id)` links (unique couple,
  idempotent). Ownership is checked first: an unknown contact id or one owned by
  another user returns 404; a contact owned by the user but from another company
  than the application's position returns 400.
- `POST /positions/{positionId}/applications` accepts an optional `contactIds`
  list in `ApplicationRequest`; when non-empty, contacts are validated with the
  same rules as `POST /applications/{id}/contacts` before the application is
  saved, so an invalid id aborts the creation in the same transaction.
- `GET /applications/{id}/contacts` reuses `ContactResponse` (same DTO as
  `GET /contacts`), filtered through the application's owner (404 otherwise),
  ordered by company name then contact name.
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

- Done: US13 on `feature/contact-candidature` — new `V6` link table
  `application_contact` with a unique `(application_id, contact_id)` couple,
  entity `ApplicationContact`, `POST /applications/{id}/contacts` (raw
  `List<Long>`, idempotent) and `GET /applications/{id}/contacts` (reuses
  `ContactResponse`). Ownership is checked before the company match: 404 for an
  unknown id or another user's contact, 400 for a contact of the user from
  another company.
- `.\mvnw.cmd test` passes (V6 applied, Hibernate `validate` OK) and manual
  Postman checks matched the expected behaviour; US13 is now in the **Done**
  table.
- Also included: `opencode.json` permission allowing `./mvnw.cmd *`.
- No blockers or open questions. Next story: US18 (unit and integration tests,
  High), to be handled by a dedicated sub-agent configured later.
- Check first on resume: `git status`, `git diff`, database running, `.env` present
