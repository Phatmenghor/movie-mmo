# ShadowMovies reference migration and verification

ShadowMovies runs at [http://localhost:3300](http://localhost:3300). The working reference was `/Users/shadow/Freelance/tool_all`, revision `1c6ab2c`. Its source tree remained clean. Screenshots use isolated test accounts and databases, with no reference application data imported into ShadowMovies.

## Source and architecture

| Area | Initial difference | Implemented |
| --- | --- | --- |
| Frontend theme | Partial token copy and separate movie admin CSS | Byte-identical tool_all global CSS and Tailwind configuration. Self-hosted Plus Jakarta Sans and Noto Sans Khmer assets match the reference. The public player and catalog use scoped movie-specific CSS. |
| Login and admin | Standalone login, tabbed dashboard and compact custom table | Adapted reference auth layout, AuthCard, dashboard layout, responsive sidebar, navbar, profile menu, themes, toast providers, CardHeaderSection, user and role pages, data table, forms and dialogs. |
| Authentication | Two-hour bearer token and client-only logout | Reference JWT claims and Axios/Redux coordination, adapted to five-minute bearer tokens, HttpOnly SameSite Strict refresh cookies, same-origin credential checks and PostgreSQL-backed rotation and revocation. HTTPS deployments use Secure cookies. |
| Spring | Controller classes contained SQL and business logic | Feature packages for authentication, administration, catalog, video and media. Auth and audit use DTOs, mappers, models, service interfaces and implementations, repositories and specifications. Catalog, provider and media services retain JDBC for existing SQL and transactional storage behavior. |
| API | Unwrapped responses | Spring JSON endpoints use the reference `ApiResponse` envelope under `/api/v1`. Managed lists for movies, genres, ads, media assets, users, roles and audit logs use the shared `PaginationResponse` and `PaginationMapper`. |
| Data | Numeric account and catalog identities | V5 adds roles, permissions, sessions and audit logs. V6 adds nullable Khmer catalog metadata. V7 adds the account UUID and soft-deletion/audit fields. V8 adds catalog and provider UUIDs, genre image references and Khmer ad titles. V9 adds audit-log UUIDs and auditing fields. Existing movie URLs and catalogue foreign keys continue to use numeric IDs. |

Representative direct source reuse includes `frontend/src/styles/globals.css`, `frontend/tailwind.config.ts`, `frontend/src/components/ui`, `components/layout/{dashboard-layout,dashboard-sidebar,admin-navbar,card-header-section}.tsx`, `components/shared/common/data-table.tsx`, `components/shared/form-field`, `components/shared/modal`, and the auth, users and audit Redux features under `frontend/src`. Backend reference sources include `BaseUUIDEntity`, `StringTrimEntityListener`, `BaseSpecification`, `BaseFilterRequest`, `PaginationMapper`, `ApiResponse`, `PaginationResponse` and the adapted `JWTGenerator`.

### Access and audit

Backend permissions control administrative routes, and the sidebar and actions reflect the current account's permissions. Administrator privileges are reserved to the built-in role. Users can be created, filtered, sorted, assigned roles, disabled and soft-deleted. Password reset and explicit session revocation invalidate refresh sessions. Password change retains the current session and revokes the user's other sessions. Audit records use internal actor IDs and operation metadata, with a configurable 90-day default retention. Refresh credentials and passwords are excluded from audit entries.

### English and Khmer

The public site uses the reference English/Khmer provider and switcher with a ShadowMovies cookie, server-side detection, and English fallback. Staff sign-in, admin navigation, and staff API messages use English. The public preference persists through staff navigation and authentication. The stable public routes support alternate language query links and localized metadata. Bilingual forms store nullable Khmer movie titles, descriptions and summaries, genre names, and advertisement titles. Existing text supplies English fallback.

The dictionary check passed for **603 equivalent keys**, including UTF-8 decoding, syntax, duplicate keys, placeholder parity and static translation references. Chromium verified Khmer rendering, the loaded local font, search by Khmer title, localized metadata, mobile navigation, validation and token recovery. Full translation coverage of all possible backend messages and shared-component edge states was not independently verified.

## Browser comparison

Chromium captured 24 screenshots per app across light and dark themes. Desktop captures used 1440×900, mobile used 390×844, with device scale factor 1, font loading awaited and dynamic account text masked. Six sampled regions per theme matched pixel-for-pixel in the comparison run: breadcrumb, search field, create button, header edge, collapsed sidebar edge and dialog upper border. The measurements cover only the sampled regions.

| Screen | tool_all | ShadowMovies |
| --- | --- | --- |
| Login | [Reference](evidence/reference/light-login.png) | [Target](evidence/target/light-login.png) |
| User management | [Reference](evidence/reference/light-users.png) | [Target](evidence/target/light-users.png) |
| Collapsed sidebar | [Reference](evidence/reference/dark-collapsed.png) | [Target](evidence/target/dark-collapsed.png) |
| Profile dropdown | [Reference](evidence/reference/light-profile.png) | [Target](evidence/target/light-profile.png) |
| Create user | [Reference](evidence/reference/light-user-create.png) | [Target](evidence/target/light-user-create.png) |
| Edit user | [Reference](evidence/reference/light-user-edit.png) | [Target](evidence/target/light-user-edit.png) |
| Mobile filters | [Reference](evidence/reference/dark-mobile-filters.png) | [Target](evidence/target/dark-mobile-filters.png) |
| Pagination | [Reference](evidence/reference/light-pagination.png) | [Target](evidence/target/light-pagination.png) |
| Confirmation | [Reference](evidence/reference/light-confirmation.png) | [Target](evidence/target/light-confirmation.png) |
| Public Khmer playback and English admin | — | [Watch](evidence/khmer-watch.png), [Users](evidence/english-admin-users.png), [Mobile sidebar](evidence/english-admin-mobile-sidebar.png) |

Intentional differences include the logo, public-only language switcher, movie navigation, dashboard data, available roles and account providers. The reference Google/registration/account-recovery flows were outside the existing ShadowMovies staff-account model. The comparison found unnamed icon-only controls, now labeled while retaining their reference styling.

## Verification

| Check | Result |
| --- | --- |
| Maven | 8 tests passed in the API standardization follow-up. |
| Frontend | Dependency installation, TypeScript, production Docker build and 1 Vitest test passed. ESLint exited with zero errors and retained warnings, including reference hook diagnostics. |
| Docker integration | 8 of 8 stages passed with migrations through V9, permission enforcement, media persistence, provider configuration, source ordering, advertisements and Chromium coverage. |
| Auth API | Five groups passed covering bad credentials, disabled users, access and refresh expiry, rotation, reuse detection, logout, password change and revocation. Chromium saw five simultaneous expired-token responses handled by one refresh. |
| Browser | English and Khmer, desktop and mobile, theme switching, profile password change, user CRUD and search, permission assignment, genre CRUD, advertisement upload and CRUD, movie and source management, and mocked player switching/failover. |
| Media | 9 unit tests passed. The integration run confirmed Base64 files on disk, decoded binary delivery, input-size and malformed-image rejection, cleanup, and persistence through a container restart. |
| Redis | Verified namespace isolation, hits, TTL, revision invalidation, PostgreSQL fallback and cache repopulation after restart. |
| Final Docker state | Only the five healthy ShadowMovies services remain. Both the homepage and admin login returned HTTP 200. Reference and verification containers and networks were removed after testing, with database volumes and media retained. |
| Recovery | A pre-migration PostgreSQL dump and media archive restored to an isolated staging database. Live counts of users, movies, genres, ads and indexed media matched pre-upgrade counts. |

### Remaining limits

Live Dailymotion and PeerTube API uploads require authorized provider account configuration, which is absent from this deployment. Rumble uses manual upload. Browser playback tests used mocked provider frames, so they establish ShadowMovies switching and recovery behavior. Live stream playback, provider-side access controls, quotas and player locale behavior remain unverified. [Dailymotion upload API](https://developers.dailymotion.com/docs/upload-videos) · [PeerTube video operations](https://docs.joinpeertube.org/api-rest-reference/api/video.html) · [Rumble upload help](https://rumble.support/help/how-to-upload-a-video)

ShadowMovies shares the reference design system and applicable UI code. Complete screen equivalence and a uniform JPA conversion for every movie feature remain outside the verified result.


## Versioned API and typed management lists

- Each Spring route declares a single path. The Next.js proxy forwards only the versioned API. The media service checks uploads through `GET /api/v1/admin/media/upload-session`. The account profile is available at `GET /api/v1/users/profile`. The former legacy aliases were removed, and image uploads and binary delivery keep their separate endpoints.
- Catalog, provider, source, profile and media boundaries now use validated request DTOs and typed payloads. Success responses, including successful deletes, return `ApiResponse<T>`. Validation and permission failures retain stable error codes. UUID account APIs and the existing numeric movie URLs are preserved.
- Movies, genres, advertisements and media consume a reusable frontend hook that uses the same one-based API paging contract as user, role and audit management. Search and ordering run on the server. The movie list supports genre and publication filters, and the ads list supports enabled status. Sort fields are allowlisted and ordering uses an ID or path tie-breaker.
- The adapted Spring AOP implementation records controller outcomes and service timing without serializing request arguments, bodies, headers or exception details. Administrative CRUD audit entries use explicit annotations. Authentication, user status and role-assignment audit events stay in their services so the operation outcome and actor are available inside the transaction.
- Missing movie detail pages preserve HTTP 404. Catalog loading skeletons are scoped to the home and listing pages so they cannot commit a success status before a movie existence check.
- This update required no new Flyway migration. The typed public cache uses a new Redis key prefix (`shadowmovies:v2:`), and PostgreSQL remains authoritative. Catalog and video still use feature-specific JDBC queries, and the fixed provider inventory and per-movie source list remain compact contextual lists.


### Follow-up verification

- The standard Docker build passed after adding an npm download cache to recover from a registry connection reset. The deployed stack started through `deploy/scripts/start.sh`, and its frontend, backend, media-storage, PostgreSQL and Redis services all reported healthy.
- The final isolated run passed all 8 live-stack stages, all 5 auth groups, and Redis hits, TTL, revision invalidation, offline fallback and restart recovery. The cache repopulated 14.9 seconds after Redis became healthy. Chromium observed five simultaneous expired requests sharing one refresh. It also verified movie status filtering and reported no unhandled page errors or ShadowMovies responses with HTTP 5xx.
- The frontend type check, 1 Vitest test, 593-key English/Khmer dictionary check, 8 Maven tests and 9 media tests passed. ESLint reported 0 errors and 44 warnings.
- The light and dark reference and target captures above were refreshed. Each theme matched across the six sampled regions. The page-size selector uses the shared styled select in ShadowMovies, while the reference capture has a native select. The account table columns and action widths differ with tool_all-specific account data and ShadowMovies sort controls.
- The reference and isolated verification containers were removed after testing. Only the main ShadowMovies Compose project remains running. The reference source tree was clean after verification.


## Spring media storage and project keys

Flyway V10 extends the media index with project, filename, category, dimensions and creation time. PostgreSQL stores variant metadata for both modes. File mode writes JPEGs under the project and UTC month, and the development profile defaults to PostgreSQL bytes. The Spring service serves old Base64 URLs from the mounted legacy tree. New uploads produce compressed 320px and 1600px variants, with a small-only option for avatars.

Administrators create projects and rotate or revoke their keys through Swagger. A project key is scoped to its own namespace, and only its digest is persisted. Listing images uses the shared pagination contract and a database specification. Single and bulk deletion queue background cleanup. Catalog and profile mutations enqueue cleanup in the same transaction as the changed reference. The worker checks for remaining references and removes indexed records, database payloads and file variants as applicable. Audit events include the project code without the key or uploaded content.

The file-mode integration suite passed 8 stages, including JPEG delivery, batch upload, key isolation and rotation, bulk cleanup, shared image references, restart persistence and Chromium workflows. The independent development-profile test passed PostgreSQL writes, legacy URL delivery, Swagger coverage and profile cleanup. Authentication and Redis suites passed. The deployment runs five services, including the standalone Spring Boot Resource Storage service.

## Shared backend structure

Movie and Resource Storage are separate Spring Boot applications. Each keeps global HTTP error handling in `shared/error` and request security in `shared/security`. Feature packages own controllers, DTOs, repositories, specifications and service interfaces, with concrete services under `service/impl`. The Movie media gateway validates typed requests and delegates image persistence and asset specifications to Resource Storage. Resource Storage logs controller outcomes and service duration through AOP without logging request content or keys.

## Lombok DTOs and MapStruct

Movie and Resource Storage now use ordinary Lombok classes for HTTP and internal value objects. Immutable DTOs retain constructor binding, field validation and the existing JSON names. Both Maven and Docker builds load the constructor metadata configuration. Passwords and tokens are excluded from generated string output. Multipart uploads, query filters and configuration properties still bind through Spring.

MapStruct now handles account and native video projections, catalog writes, role writes and audit event mapping. Existing catalog, role, audit, project and media response mappers remain in use. Validation, publication rules, permission assignments and image cleanup decisions stay in feature services. Native queries still return maps at the repository boundary, where existing PostgreSQL scalar types are converted explicitly.


Both Maven builds and both backend Docker images built successfully. The Movie Maven suite passed 8 tests. Resource Storage has no separate Maven test cases, and its contracts were exercised by the live-stack suite. The full Docker run passed 8 integration stages and 5 authentication groups, including Chromium refresh after four simultaneous expired requests, Redis restart and recovery, and PostgreSQL-backed media uploads. The five services started successfully in the main deployment.

Before the public-only locale change, the shared table gained translated record counts and scroll control labels. Chromium captured the former [Khmer admin users table](evidence/khmer-users.png). The current frontend build, TypeScript check, 1 Vitest test and 603-key dictionary check passed. ESLint reported 0 errors and 41 warnings.


## Environment profiles and public-only localization

Both Spring services keep common settings in `application.yml` and have separate `application-local.yml`, `application-dev.yml`, and `application-prod.yml`. Local and dev enable Swagger by default. Resource Storage uses PostgreSQL bytes in dev and file storage in local and prod. Bundled Compose defaults both services to local. Production gets explicit host settings from the deployment environment, and Swagger defaults to off.

The server and client enforce English on staff routes. The stored public choice remains available to catalog, search, metadata, and playback. Admin can still edit Khmer movie and genre content for customers.

Java was formatted with google-java-format in AOSP mode, web source and YAML with Prettier, Maven XML with xmllint, and shell scripts with shfmt. The reference global stylesheet, Tailwind configuration, dependency lockfiles, and applied Flyway migrations were preserved.

The local Docker profile passed all eight integration stages and all five authentication groups. The dev profile passed PostgreSQL-backed image writes, variant delivery, legacy image URLs, and cleanup. Separate production and default profile checks started both Spring services and confirmed that OpenAPI returned HTTP 404. The deployed local profile returned HTTP 200 for OpenAPI on both services.

Chromium verified the English staff login and admin pages while the browser retained a Khmer public preference. The public catalog returned to Khmer after logout. The test covered desktop and mobile admin navigation, CRUD and token refresh. Four simultaneous expired API responses shared one refresh. The final production build, Maven tests, TypeScript check, 603-key dictionary validation and the frontend unit test passed. ESLint reported 41 existing warnings and zero errors. All five ShadowMovies services remain healthy, and the verification containers were stopped.


### Earlier profile imports

An earlier layout loaded connection and deployment settings through profile imports. The direct profile fields below replace those imports. Compose still passes optional environment overrides through to Spring.

Docker smoke tests verified both applications with the default and production profiles and confirmed that Swagger is disabled in both. Setting `SWAGGER_ENABLED=true` enabled OpenAPI and Swagger UI in the isolated production stack. The rebuilt local deployment served both OpenAPI documents and the staff login page.

The deployment-settings refactor passed 8 Maven tests, all 8 live-stack stages, and all 5 authentication groups. The live-stack run also verified Redis recovery, Chromium's shared refresh request, and PostgreSQL image storage under the dev profile. All five services in the main ShadowMovies deployment are healthy. Temporary verification containers were removed.


### Visible connections and upload defaults

Each Spring profile file declares its PostgreSQL connection and upload limits directly. Movie profiles also list their Redis connections. The main YAML selects `local` unless the environment selects another profile and contains shared settings. Both services default to 10 MB per file and 82 MB per multipart request. Application-level provider uploads use the configured servlet limit by default, and image storage uses the same per-image default as its multipart parser.

The live stack accepted a 10 MB upload through the Movie gateway and a two-image batch totaling 12 MB. A file one byte over 10 MB returned HTTP 413 from both services in local, production, and default profile checks. All eight browser and live-stack stages and eight Maven tests passed. The five main services are healthy.

The follow-up run passed all five authentication groups, Redis restart recovery, and dev-profile PostgreSQL image storage. Both temporary verification stacks were stopped.


## Role-only access and controller cleanup

Movie authorizes access through the existing Administrator and Editor roles. Editor retains catalog, media, advertisement and video-source management, plus provider reads. Administrator retains account, role, settings, audit and provider administration. Custom role records and assignments remain intact. Custom roles can sign in and use their own account endpoints, with staff APIs reserved for the two built-in roles. The old permission tables remain in PostgreSQL for existing-data compatibility. They are no longer used for authorization. The role editor and user responses no longer expose permission grants.

Auth controllers delegate to a typed exchange service. CSRF origin checks, login limiting and refresh cookie construction are reusable components. Refresh rotation, failure response codes, expiry, and logout retain their existing behavior. Image delivery uses standalone request and response DTOs, shared storage headers, and a component for cache and conditional response handling. List and query filters have dedicated DTO packages.

The development Compose YAML includes bootstrap credentials and loopback port bindings. Startup works without an environment file on a fresh database, and existing configuration overrides still apply.

## Consolidated media API and image variants

Resource Storage has one media controller and one media service implementation. Project-key operations cover single upload, batch upload, metadata and paginated reads, single deletion, and project-wide deletion. The existing public image path serves image bytes. Movie now validates its image references through the scoped metadata endpoint and uses the paginated endpoint for media totals. The dedicated storage metrics and reference endpoints were removed with their callers.

The payload entity inherits the UUID base using the asset UUID as its primary key and foreign key. New Flyway migrations V26 in Movie and V11 in standalone Resource Storage add the base fields and optional sidecar data without rewriting the existing main payloads. A single upload stores one compressed JPEG. Each batch image stores a 320 px JPEG, a 1600 px JPEG, and the original bytes with their detected image type. Both file and PostgreSQL modes support all three. Variant-specific ETags allow conditional requests for each representation independently.

File writes and database commits complete before the API acknowledges an upload. Operational logs use a bounded asynchronous console appender. Deletion follows the existing soft-delete behavior and hides assets and their variants from public reads while preserving their underlying data.

The focused media suite passed in file and PostgreSQL modes. Chromium opened the media administration page through the Movie frontend. The focused suite checked key isolation, pagination, single and bulk deletion, all three batch URLs, exact original bytes, and conditional GET. The standalone API suite passed against its own database. Movie and Resource Storage passed 70 and 84 Maven tests respectively. The current broad integration script stops before media testing because it still queries the removed genres table. The focused suite exercises the media changes against the current catalog schema instead.

### Small, Medium, and Original sizes

Movie V27 and standalone Resource Storage V12 add byte counts to the media asset table. New uploads record the sizes as the files are written. New batches use a 320 px Small JPEG, a 1024 px Medium JPEG, and the untouched Original. The previous Large URL remains an alias for Medium. Existing stored JPEGs retain their resolution. The Movie administration table shows the byte counts in three columns and leaves unavailable variants blank.
