# 📦 Changelog

This file tracks all notable changes to this repository, following
the [Keep a Changelog](https://keepachangelog.com/en/1.0.0/) format
and [Conventional Commits](https://www.conventionalcommits.org/) standard.

---

## [1.4.18] - 2026-12-02

- **Statistic events**
    - Publishing an activity, creating a trace, adding a skill, requesting a feedback, sending a
      feedback and sending the first assessment are sent to the statistics service, with the
      institution and the program of the actor resolved by the back office.
- **Update process**
    - New properties `avenirs.statistics.enabled`, `avenirs.statistics.events.endpoint`,
      `avenirs.statistics.api-key` and `avenirs.statistics.actor-secret`. The actor secret must be
      the same as the one of the security service.

## [1.4.17] - 2026-11-17

- **File registry moved to the common library**
    - The domain model, the JPA entity, the repository and the three storage backends of the file
      feature now come from `avenirs-portfolio-common`, which every service can embed to own its
      files. The `/files` and `/storage` endpoints, the default profile and cover pictures and the
      seeders stay in this service.
    - The uploader of a file is held as a plain identifier: `file.uploaded_by` no longer references
      the `user` table.
    - File contents travel as streams. An upload hands the multipart part over, a download writes
      the stream of the storage backend to the response with its length announced, and the zip of a
      kit copies each media through instead of gathering it in memory.
- **Update process**
    - New property `file.registry.enabled=true`. Without it the service fails at startup with a
      missing bean.
    - The migration drops the foreign key `FKj9th1p06bn6hnlwbtafeowlch` on `file.uploaded_by` and
      creates the index `idx_file_uploaded_by` in its place. The column keeps its name, its type and
      its `NOT NULL` constraint.

## [1.4.16] - 2026-10-15

- **Activity authorizations**
    - New object `ActivityAuthorization` linking a staff, an activity and a set of rights
      (`EActivityRight`: `LEADER`, `EDIT`, `MANAGE_AUTHORIZATIONS`, `FEEDBACK`, `EVALUATION`,
      `PUBLISH`) (#2886). A draft carries its own authorizations, in its own table, the way it
      already carries its own title or its own files.
    - The author of a new draft, activity or duplicate is granted every right as a fallback. An
      activity, as well as a draft, must keep at least one staff holding the leader, edit,
      publish and manage authorizations rights together; a definition without one is rejected with
      400.
    - New endpoints `GET /me/activities/{activityStatus}/{activityId}/authorizations`, open to any
      staff holding a right on the activity or on the draft (authority `activity:read:contextual`),
      and `PUT /me/activities/{activityStatus}/{activityId}/authorizations`, reserved to the manage
      authorizations right (authority `activity:update`). `DRAFT` addresses the authorizations of
      the draft, `PUBLISHED` and `UNPUBLISHED` those of the activity. Both return the staffs (`id`,
      `firstName`, `lastName`) with their rights. The `PUT` replaces the whole definition: a staff
      left out loses its rights.
    - Editing the rights of a draft leaves the published activity untouched until the draft is
      published, exactly like its content. Creating the edition draft of an activity copies the
      authorizations of the activity, publishing the draft hands them back to the activity, and
      deleting the draft leaves the activity ones in place. The authorizations of a live activity
      stay directly editable through the `PUBLISHED` path, so a reviewer can be added without
      waiting for a publication.
    - The author no longer carries any authority. Publishing and unpublishing require the publish
      right; editing a draft, its files and its banner, deleting it and creating the edition draft
      of a published activity require the edit right; reading a draft or downloading its files
      requires one of the management rights; every staff operation on feedbacks (details, answer,
      submit, attachments, history, dashboard and lists) requires the feedback right on the
      activity, and the ask-for-feedback notification reaches every staff holding it.
    - `ActivityContentDTO` lost `isAuthor` and gained `rights`, the rights of the logged-in staff
      on the activity or on the draft being read (empty for a student). `ActivityStaffOverviewDTO`
      lost `author` and gained `leaders`, the staffs holding the leader right.
      `AuthorDTO` became `StaffInfoDTO` (`id`, `firstName`, `lastName`), still carried by
      `ActivityOverviewDTO.author` on the student side.
    - The staff working space lists the published activities the staff holds any right on, and the
      drafts and unpublished activities it holds a management right on, whoever authored them.
- **Update process**
    - New tables `activity_authorization` and `activity_authorization_rights`, holding the rights
      on published activities, plus `activity_draft_authorization` and
      `activity_draft_authorization_rights` for the drafts. Each couple activity and staff is
      unique in its table.
    - The migration grants every right to the author of each existing activity and draft. It
      relies on `gen_random_uuid()` and therefore needs PostgreSQL 13 or later.

## [1.4.15] - 2026-09-28

- **Terms of use acceptance**
    - New endpoint `POST /me/cgu/accept`, without any parameter, which reads the highest published version from the
      back office and records it as accepted by the logged-in user, dated from the moment of the call. It returns the
      identifier of the accepted version, that date and `isLastVersion` (#2746). Accepting a version already accepted
      returns the first acceptance untouched, so a double click does not move the date.
    - It carries no authority of its own: any authenticated user has to be able to accept the terms of use, whatever
      the permissions carried by their roles.
    - `GET /me` gained `acceptedCgu`: the identifier of the last version the user accepted, its acceptance date and
      `isLastVersion`, which saves the front from comparing it with the published version itself. It is `null` as long
      as the user never accepted anything.
- **Update process**
    - New table `cgu`, one row per version accepted by a user, holding the user, the identifier of the version and the
      acceptance date. The couple user and version carries a unique constraint, so accepting twice adds nothing, while
      accepting a newer version adds a row and leaves the previous acceptances in place.
    - New cache `latestCguId`, five minutes, holding the identifier of the published version. `GET /me` reads it to
      answer `isLastVersion` and is called on every page of the front, so it must not reach the back office each time.
      The acceptance itself does not read the cache. A version published in the meantime is therefore reflected in
      `isLastVersion` within five minutes.
    - New property `avenirs.back-office.cgu.latest.endpoint`, default
      `${avenirs.back-office.base-url}/cgu/latest`. It must point at the back office of the environment, which serves
      the published terms of use without authentication.

## [1.4.14] - 2026-09-28

- **File content exposed to the other services**
    - The `FileClient` contract of `avenirs-portfolio-common` gained `fetchContent`, which returns the raw bytes of a
      file. The back office reads the published terms of use through it (#2691). In process it delegates to
      `FileResourceService`; over http it is served by the already public `GET /storage/{fileId}`, so no new endpoint
      and no new authority here.
    - The implementation itself landed with #2758, which bumped the submodule to the common carrying the contract and
      had to complete `LocalFileClient` to keep this service compiling.

## [1.4.13] - 2026-09-24

- **File upload exposed to the other services**
    - New endpoint `POST /files`, which takes a multipart `file` part and an optional `isRestricted` part and returns
      the created `FileDTO`. It carries no authority of its own, its callers being guarded by the back office, which
      owns the terms of use upload (#2683). It does require an authenticated request though, hence its own path: it
      deliberately sits outside `/storage/**`, which `security.permit-all-paths` opens so that file contents can be
      served publicly.
    - The file feature is now reached through the `FileClient` contract held by `avenirs-portfolio-common`, whose
      current implementation delegates in process to `FileResourceService`. This is the seam for the extraction of the
      feature into its own service; `get` and `delete` are part of the contract but are not served yet.
    - `FileDTO`, `EFileType`, `FileSize` and `FileTypeNotSupportedException` moved to `avenirs-portfolio-common`, where
      the shared contract needs them. Only their package changed.

## [1.4.12] - 2026-09-18

- **Search for association without a source element**
    - New endpoint `GET /me/associations/{contextType}/{associatedContextType}/search` (query params `keyword`, `page`,
      `pageSize`, authority `association:manage`), which completes the mutualized association endpoints introduced by
      the association refactor (#2666).
    - It searches the elements of type `associatedContextType` that can be associated with an element of type
      `contextType` that does not exist yet, so the creation drawers of the front (#2708) can pick the elements to
      associate before creating the element itself.
    - It returns the same `PagedResponse<AssociationSearchResultDTO>` as
      `GET /me/associations/{contextType}/{elementId}/{associatedContextType}/search`, with the `disabled` flag carried
      by the element itself (a finished declared activity for instance) but without the "already associated" flag, which
      has no meaning without a source element.
    - Two context types that cannot be associated together are now rejected with a `400` instead of a `500`, on this
      endpoint and on the existing association endpoints.

## [1.4.11] - 2026-09-11

- **Student info in the student feedback list**
    - `StudentFeedbackItemListDTO` now returns a `StudentInfoDTO` instead of a `UserInfoDTO`, adding the program the
      student belongs to.
    - The program is resolved from the back office: the API sends the group id held by the student, the back office
      returns the topmost ancestor of that group.
    - New properties: `avenirs.back-office.institution.endpoint` and `avenirs.back-office.group.endpoint`.
    - Added Redis caches (24h TTL) `institutionById`, `groupById` and `programByGroupId`.
    - An unreachable back office leaves the program null instead of failing the whole list.
    - `StudentFeedbackItemListDTO` also returns the `status` of the feedback.
- **Update process**
    - Seeded students now carry an `institutionId` and a `groupId`. They hold the ids the back office derives from the
      `hai` and the `id_si_sco`, so the back office database has to be recreated for the program to resolve.

## [1.4.10] - 2025-12-09

- Unicity of additional skills (external_skill_id + type)
- Spring annotations removed from domain layer.

## [1.4.9] - 2025-11-25

- ** Integration with Interoperability Microservice**
    - External skills now retrieved from dedicated interoperability microservice via `ExternalSkillClient`.
    - `AdditionalSkill` entity stores only essential data locally (externalSkillId, title, type, pathSegments).
    - First-time addition of a skill progress triggers synchronization: fetches external skill details and creates
      corresponding `AdditionalSkill` entry.
    - Training path data remains stored locally for performance.
    - **Note:** Full synchronization of existing data is not implemented in this version.
    - Added Redis cache (24h TTL) for external skill details to reduce inter-microservice calls.
    - Deprecated `searchAdditionalSkills()` endpoint (to be removed in future version).

## [v1.4.8] - 2025-10-16

- Use an API key for back office microservice.

## [v1.4.7] - 2025-10-03

- Fixes remaining conflict in file
- Seeder moved from avenirs-portfolio-common to this repository (uses specific objects)
- Removed SeederRunner and SeederConfig from program feature.

## [v1.4.6] - 2025-10-01

- **Refactor**
- Back office moved to dedicated microservice.

## [v1.4.5] - 2025-09-18

- 🔄 **Refactor**
    - Common objects in shared feature moved to the repository avenirs-portfolio-common

## [v1.3.5] - 2025-07-28

- ✨ **Added endpoint for uploading attachments to traces**
    - Introduced a feature to associate an attachment with an existing trace, in a two-step process: creating the trace
      and retrieving its ID, then uploading the associated file via a new dedicated endpoint.
    - Added a new `feature/file` folder containing abstract classes to facilitate future externalization of file upload
      handling into a dedicated microservice, reusable for both trace attachments and profile photos.
    - Defined the list of supported file types based
      on [MimeTypes.txt](https://github.com/GIP-RECIA/esup-publisher/blob/main/src/main/resources/MimeTypes.txt).
    - Configured upload size limit to 50MB via Spring, adjustable as needed.
    - Remaining points to address in future versions: duplicate attachment handling and automatic deletion of trace if
      attachment upload fails.

## [v1.3.4] - 2025-07-23

- 🛠️ **Enhancements to `StudentProgress`**
    - Added `LocalDate startDate` and `LocalDate endDate` fields to determine if a training is ongoing or completed.

- ✨ **Enhancement of `SkillDTO`**
    - Added a new field `boolean isProgramFinished` indicating whether the associated training program is finished.

- ✨ **New Endpoint `/me/skill-level-progress`**
    - Returns all `SkillLevelProgress` of the connected student for the **Life Project** tab.

## [v1.3.3] - 2025-07-23

- ✨ **Introduction of `PageCriteria`**
    - Added a new `PageCriteria` class to manage pagination defaults.
    - Services now require a `PageCriteria` object instead of separate `Integer page` and `Integer pageSize` parameters.
    - Provides better handling of default pagination values and ensures consistency across the API.

- ✨ **Enhancements to `SortCriteria`**
    - `SortCriteria` now includes built-in default values.
    - It can no longer be `null` and defaults to alphabetical ordering if no criteria is provided.

## [v1.3.2] - 2025-07-21

- ✨ **Enhancement of `SkillView` Payload**
    - Added a new optional field `lastAchievedSkillLevel` to the `SkillView` payload.
    - This field represents the **last skill level completed by the student**.
    - The field may be `null` if no skill level has been completed yet.

## [v1.3.1] - 2025-07-21

- 🛠️ **Introduction of `AvenirsBaseModel`**
    - Added a new abstract class `AvenirsBaseModel` to centralize common behavior across domain objects.
    - Provides a shared implementation of:
        - `id` property management.
        - `equals` and `hashCode` methods based on `id`.
        - A consistent `toString` format for all domain models.
    - This change improves code consistency and reduces duplication across the domain layer.

## [v1.3.0] - 2025-07-18

- 🔄 **Refactored ProgramProgress / SkillLevel**
    - Introduced `StudentProgress` as the main entity representing a student’s progress within a `TrainingPath`.
    - Introduced `SkillLevelProgress` to track a student’s progress on a specific `SkillLevel`.
    - Redesigned the relationships between `ProgramProgress`, `StudentProgress`, and `SkillLevelProgress` for improved
      data consistency and clarity.

- ⚠️ **Breaking Change**
    - This version requires a **full database reset**.
    - Run the following command from `srv-dev`:
      ```bash
      npm run api:reset-db
      ```

## [v1.2.0] - 2025-07-08

- 🛠️ **Added Liquibase Changelog Generation Feature**
    - Introduced the capability to generate and apply Liquibase changelog files.
    - Use `npm run api:reset-db` to initialize the database with all changelogs applied.
    - Generate new changelog files with `npm run api:generate-changelog`.
    - Apply new changelogs either by resetting the database or updating it with `mvn liquibase:update`.
    - **Note:** Always review generated changelog files for accuracy and completeness.

## [v1.1.1] - 2025-07-03

- ✨ Refactor Seeder System
- 🛠️ Introduced `SeederConfig` to centralize and group all seeding constants
- 📦 Split seeders: one seeder per entity
- 🔄 Fake entities now depend solely on persistence (JPA) entities instead of domain classes

## [v1.1.0] - 2025-06-30

- Add CORS configuration.

## [v1.0.4] - 2025-06-30

- Added language management using a RequestContext.

## [v1.0.3] - 2025-06-26

- Fix missing programProgressId in /me/ams/view/ end point.
- Fix incorrect handling of pagination default values

## [v1.0.2] - 2025-06-20

- /me/ams/view/ end point.
- Start of refactoring for the seeding process.

## [v1.0.1] - 2025-06-11

🏁 Initial version : this marks the beginning of the changelog tracking for the project.

- Exclusion routes for SpringSecurity based on a property.
- Changelog added.
- Unit tests for the package security.
