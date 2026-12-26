# Progress

## Phase 1

- Created the repository on `feat/material-request`, the Spring Boot and App Router projects, and the same-origin API rewrite.
- Added shared and dev-only Flyway migrations, development and test database configuration, administrator bootstrap, dev fixtures, and a protected default HTTP configuration with a public health endpoint.
- Added the bootstrap unit tests, opt-in MySQL startup test, and rewrite tests.
- Added setup instructions, repository rules, and phase documentation.

## Blockers and open questions

- Original question wording, order and required rules were recovered from two connected Drive screenshots. The exact choices for both required dropdowns are still missing.
- A PSE School of Business logo was found locally and placed at the asset path. Its approval and logo-based color sampling remain pending.
- Package registry DNS and database sockets are restricted in this workspace. The npm install could not generate a lockfile.

## Verification

| Check | Result |
| --- | --- |
| Java and toolchain | Default Java 25.0.5.1, Java 21.0.13.1 available and selected for backend checks, Maven 3.9.12, Node 22.22.0, npm 11.11.1, MySQL client 8.4.13. |
| `mvn verify` and `spring-boot:run` | Blocked resolving the pinned Spring Boot 4.1.3 parent. Maven Central failed DNS resolution even with a writable Maven cache. The parent is absent from the offline cache. |
| Backend source and unit tests | A temporary build against cached Spring Boot 4.1.2, without unavailable Flyway MySQL, JDBC driver and Actuator artifacts, compiled on Java 21. Four bootstrap unit tests passed. The MySQL startup test was skipped. |
| `npm install` | Online attempt returned `EAI_AGAIN`. Offline lockfile attempt returned `ENOTCACHED`. |
| Frontend test, build and start | `npm run test` could not locate Vitest. `npm run build` and `npm run dev` could not locate Next.js. |
| Rewrite configuration | Two direct Node assertions passed for the default backend origin and a configured backend origin with a trailing slash. |
| Migration SQL | A disposable MySQL 8.4 initialization applied the shared schema and development fixture statements directly, confirmed by the six table files and a final sentinel table. This exercised MySQL DDL and seed SQL outside Flyway and did not start the service. |
| Live MySQL and health | MySQL TCP and local socket probes did not connect. Docker socket access was denied. HTTP health probes on ports 8080 and 3000 failed to open sockets. |
| Configuration and Git | POM XML, frontend package JSON and the Spring YAML files parsed. `git diff --cached --check` passed. |

## Remaining

Phases 2 through 10 are pending. Phase 1 startup, end-to-end health, and builds still need to be verified with access to the pinned dependencies and MySQL.

## Continued work on 11 December 2026

- Replaced the Phase 1 frontend placeholder with the Request Services homepage and four cards. The Material Request card opens its page. The three other services show Coming Soon.
- Added separate teacher and admin sign-in page shells, plus the Material Request requester and materials sections. Submission stays disabled until server authentication, inventory, and the exact original questions are implemented.
- Added PSE fallback color tokens, reusable typography rules, Lucide icons, and local Inter and Noto Sans Khmer fonts loaded through next/font/local. The approved logo is still required.
- Added the Next.js generated AGENTS.md and npm lockfile. Installed Lucide from a cached package tarball because registry DNS was unavailable in this sandbox.
- Frontend Vitest checks passed (2 tests). TypeScript noEmit passed. Production builds failed in the sandbox because Turbopack could not bind a process port and the webpack path could not parse TypeScript showConfig output.
- Backend four bootstrap unit tests passed after selecting Mockito's subclass maker. The full Maven verify still failed resolving a Maven plugin dependency through the read-only cache and unavailable DNS.

The remaining phases have not met their definition of done. The exact Google Form questions and approved PSE logo are required for the requested final product.

## Original question discovery

The connected Drive contains two screenshots of the original Material Request Google Form. They confirm the wording and required state of six questions. The two dropdowns are closed in the screenshots, leaving their options unknown. A `V2` migration now adds columns for the answer fields that are not supplied by the account or the materials picker. The remaining question options are requested from the user.

A PSE Institute School of Business logo PNG was found in a local temporary asset directory and copied to the expected frontend brand path. Its provenance as the team's approved final asset has not been verified.

The stakeholder clarified that the dropdown choices are not available yet and asked to continue. The two choices are temporarily free-text fields, with the deviation recorded in REQUIREMENTS.md. The request flow remains unfinished because authentication, inventory, decisions and email still need implementation and their selected dependencies are unavailable through the restricted package registries in this workspace.

## Approved UI redesign (11 December 2026)

- Rebuilt the public homepage, request form presentation, success page, both sign-in shells, general admin dashboard, material overview, request list and details, inventory, and teacher management using shared PSE colors and components. The ten reference screens map to actual routes; the teacher sign-in and teacher management routes are retained for existing functionality.
- Added an expandable Material Overview group to the responsive admin sidebar. The three inactive services remain visibly Coming Soon. The General Dashboard now presents services, while Material Overview shows real request and stock data.
- Added an admin-only, read-only `/api/admin/materials/movements` endpoint and Stock History page. Existing stock transactions and movement writes were not changed.
- Verification: Java 21 `mvn verify` passed with 8 tests run and 1 MySQL integration test skipped. Frontend `npm run test` passed 2 tests, TypeScript `--noEmit` passed, and `npm run build` passed using webpack, including all 13 routes. The original Turbopack build failed because its CSS worker could not bind a process port even outside the sandbox; the frontend build script now selects webpack.
- No live MySQL end-to-end request, decision, or stock movement flow was run in this workspace. The original dropdown choices and approved final logo are still outstanding as recorded above.

## Continued implementation after phase stops were waived

- Added session sign-in, CSRF cookie handling, account lockout, role rules, active-material lookup, request submission, approval and rejection handlers, inventory management, dashboard summary, teacher account management, and the matching frontend screens.
- Approval locks the request and material rows, checks stock, writes deductions and movements, and inserts a notification in one transaction. Rejection records a reason and notification without changing stock. An after-commit listener processes `MAIL_MODE=LOG` notifications. Admin resend handles failed and old pending rows.
- The original dropdown choices remain unknown. `You are:` and `Your section` remain required free-text fields temporarily. This does not reproduce the original options.
- SMTP through Spring Boot Mail, Mailtrap and Resend is not implemented. SMTP mode records FAILED. The startup guard blocks the Resend host outside production. Real email has not been sent.
- The TanStack Query, React Hook Form, Zod, shadcn/ui, Spring Boot Mail and Thymeleaf packages are unavailable in the local caches and package registry access remains blocked. The current UI and log mail path use the available dependencies. This is a stack deviation, not the requested final architecture.
- `mvn -B -o test` passed: 8 tests, 0 failed, 1 MySQL integration test skipped. Three service tests cover already-decided, insufficient-stock and rejection-reason branches. `mvn -B -o verify` compiled and ran tests, then failed in `maven-jar-plugin` because its artifacts cannot be downloaded in offline mode. `npm run test` passed 2 tests. `npx tsc --noEmit` passed. `npm run build` failed because Turbopack could not bind a process port in the sandbox. These checks do not cover request and stock concurrency.
- MySQL connectivity, backend startup, frontend-to-backend login and a complete request flow have not been verified in this restricted workspace.

## Approval pickup scheduling update (11 December 2026)

- Admin approval now requires a future pickup date and time in Asia/Phnom Penh. The schedule is saved with the request, displayed in request details, and included in the decision notification log.
- Added Flyway migration V3 and a backend validation test. API, requirement, and user flow docs describe the schedule.
- SMTP delivery is still not configured in this build. In `MAIL_MODE=LOG`, the notification including pickup time is recorded in the application log and marked SENT; this does not send a real email.

## Approval modal validation fix

- Root cause: the browser parsed the `datetime-local` value in its own timezone while the backend interpreted the same value in Asia/Phnom_Penh. This could disable confirmation for a valid future pickup on devices in timezones ahead of Phnom Penh.
- The modal now validates against the Phnom Penh instant and shows a specific message when approval is unavailable. Inventory and server authorization remain unchanged.

## Delayed request and inventory privacy update

- Requester material responses and form no longer disclose stock or limit quantities by stock. Admin details show current stock and shortages.
- Added V4 migration for DELAYED status, delay audit data and notification type. Pending can be delayed; delayed can later be approved or rejected. Approval still locks and rechecks materials before deduction.
- Added delay dialog, filter, badge, statistics and notification template. Production SMTP can send after commit when configured; development remains in LOG mode.
- Live MySQL workflow testing needs a configured test schema.

Verification for this update: `./mvnw verify` passed the backend unit suite, including submission above stock, zero stock, delayed decisions, privacy DTO and mail failure. `npm run test` and `npm run build` passed. A live MySQL migration and request flow could not run because test database credentials were unavailable; local MySQL rejected the current account. No real email was sent.

## Resend REST and administrative workflow (14 December 2026)

- Completed the requested phase 7/9 workflow update and phase 10 verification on `feat/material-request`; preserved the existing pages and dependencies. Added backend-only Resend REST delivery with 5-second connect/15-second read timeouts, forced test routing, professional escaped HTML/plain-text decision templates and secure configuration examples. No actual API key was written into source or configured automatically.
- V5 retains records, backfills requester email snapshots and adds approval instructions plus notification provider IDs, immutable first-send payloads, UUID idempotency keys and first-attempt timestamps. Prior migrations remain unchanged.
- Approval/delay/rejection modals now show summaries, required fields, optional approval instructions, native keyboard/focus behavior, loading states and duplicate-click protection. Delay dates are required estimates. Admin details show test mode, the full notification history, provider acceptance/failure and independent per-notification retries. Legacy SENT records without provider IDs are explicitly unconfirmed.
- Notification Sending claims commit before network access. Failure preserves decisions and stock; retries reuse payload/key and never repeat the decision. Stale claims can be recovered after two minutes; retries beyond 23 hours require provider reconciliation because Resend retains keys for 24 hours. LOG sends nothing and no longer falsely reports provider acceptance.

Verification:

| Check | Actual result |
| --- | --- |
| Tooling | Java 21.0.13.1 selected through existing mvnw; Maven 3.9.12; Node 22.22.0; npm 11.11.1; MySQL 8.4.13. System default Java is 25. |
| Backend `mvn verify` via `./mvnw` | Passed. Full isolated-MySQL run: 29 tests, zero failures/errors/skips; packaged Spring Boot jar. |
| Migrations | Flyway V1–V5 applied successfully on a fresh isolated temporary MySQL test schema. Existing user database was not modified. |
| Live transactional workflow | Passed submission above stock, required delay data, failed approval rollback, delay-to-approval, email snapshot and separate notifications; competing approvals produced one deduction, movement and notification; rejection preserved stock. |
| Mocked notification tests | Passed Resend URL/auth/body/idempotency headers, forced test recipient, stored provider ID, failure preservation, frozen retry payload, sent/in-flight suppression, expired key guard, HTML escaping, multiple materials and Khmer text. Method-security test denies teacher decisions. |
| Frontend `npm run test` | Passed, 4 existing tests. |
| Frontend `npm run build` | Passed with webpack including TypeScript and all 13 routes, outside sandbox. Initial sandbox build failed parsing restricted TypeScript subprocess output. |
| Git/config | `git diff --check` passed; `.env` remains ignored. No new dependencies or secrets committed. |

Environment blockers and remaining checks:

- The configured local `material_test` account is rejected by the existing MySQL server. Isolated MySQL verification succeeded instead; its server was shut down afterward. The first sandbox initializer stalled and was stopped before the successful isolated run. Repair the local test account credentials to run against the usual schema.
- No real Resend email was sent. Replace the exposed key, configure root `.env` per EMAIL_SETUP.md, and test delivery only to the configured permitted test recipient. Mobile/desktop inbox rendering and browser interaction checks remain manual and were not claimed as passed.
- No delivery webhook, automatic recovery scheduler or reconciliation UI was added. Provider acceptance is not delivery confirmation. Pending/interrupted sends require the admin retry control after a crash.
- No approved public email-logo URL was available; emails use a branded text header. Production needs a verified official sender and backend environment settings, without application rewrites.

## Resend configuration diagnosis (14 December 2026)

- Root cause of LOG status: the local root `.env` contained `MAIL_MODE=LOG` plus `EMAIL_MODE=RESEND`, while `EmailSettings` read only `MAIL_MODE`. The import is active only with the `dev` Spring profile; reading shell variables does not show properties imported by Spring. An existing Java process also occupied port 8080 during verification, so an already-running backend must be stopped and restarted for new settings/code to take effect.
- The ignored local `.env` now selects Resend. Backend accepts `EMAIL_MODE` with legacy `MAIL_MODE` compatibility and fails startup when a configured Resend key would otherwise resolve to LOG or when RESEND lacks credentials. Provider HTTP failures now yield safe, specific notification errors without response bodies or secrets.
- `./mvnw verify` passed: 30 tests, 0 failures, 3 MySQL tests skipped. `npm run test` passed 4 tests. `npm run build` passed outside the sandbox; its sandbox attempt failed in the TypeScript subprocess. A dev-profile backend reached the existing MySQL schema and validated its migrations, then could not bind port 8080 because an existing Java process owned it. The in-sandbox startup also could not open a database socket. No live Resend send or approve/delay/reject flow was performed; provider acceptance and inbox delivery remain unverified.

## Gmail SMTP provider work

- Added Gmail SMTP via the existing Spring Boot mail dependency and JavaMailSender while retaining Resend as an optional provider. The decision templates, saved recipient snapshot, after-commit flow, and independent notification retries remain in use. The admin mode banner and retry availability now include SMTP.
- Local ignored `.env` selects SMTP and the designated Gmail sender. `SMTP_TEST_EMAIL` is intentionally empty pending a real approved test teacher address. Startup fails safely until it is configured. Live SMTP delivery is not yet verified.
- Verification for this change: `./mvnw verify` passed with 34 tests, zero failures and three MySQL integration tests skipped. `npm run test` passed four tests. `npm run build` passed outside the sandbox; the sandbox build could not parse a restricted TypeScript subprocess result. No live SMTP email was sent because the designated test teacher address has not been supplied. The App Password's validity and Gmail acceptance remain unverified.

## SMTP startup fix

- `backend/startup.log` lines 1–139 show that the `dev` profile imported the root `.env`, reached MySQL and then failed constructing `EmailSettings`: `Live SMTP recipients require the prod profile` at line 126. The local configuration explicitly had `EMAIL_MODE=SMTP` and `EMAIL_TEST_MODE=false`; this was an unnecessary SMTP-only profile restriction, not a missing dependency or Gmail connection failure.
- Removed that restriction. SMTP direct-recipient mode uses the stored requester email in any profile. The Gmail sender/App Password validation and explicit test-recipient validation remain. Exported `EMAIL_MODE=RESEND` and `EMAIL_TEST_MODE=true` were found in the tool environment and would override the `.env`; the documented start command clears those two overrides. Port 8080 was free before restart.
- `./mvnw verify` passed: 35 tests, 0 failures, 3 MySQL tests skipped. A direct-mode retry guard also rejects a frozen payload if its recipient differs from the saved requester email. The final backend then started with `dev`, connected to the existing MySQL schema, and `/api/health` returned HTTP 200. No administrative decision or live SMTP delivery was triggered, so Gmail authentication and inbox delivery remain unverified. No database records were reset or changed by this fix.

## Branded decision emails

- Reused the frontend's `pse-logo-refresh.png` as a classpath resource for SMTP. JavaMailSender embeds it by CID in the MIME message; the shared HTML layout has the PSE blue header, status colors, materials table and required footer. Resend mode uses a text fallback because its REST payload has no inline MIME attachment.
- Simplified all three subjects to the decision name without a request ID; the body retains the ID. SMTP now reads the existing `MAIL_FROM_NAME` and `MAIL_FROM_ADDRESS` and requires them to match the designated Gmail sender policy. The App Password and authentication settings were not changed.
- Pickup rendering previously accepted only `java.sql.Timestamp`; the MySQL DATETIME value can be returned as `LocalDateTime`, so approval notifications could show `null`. Both types are now interpreted as UTC instants and formatted in Asia/Phnom_Penh. Missing approval pickup data marks the notification failed without sending a false date. Decision-time pickup validation remains in place.
- Verification: `./mvnw verify` passed 37 tests, zero failures and three MySQL tests skipped. The template tests cover all three decisions, escaping, subjects, dates and null protection; the SMTP MIME test checks sender display name and CID attachment. Frontend `npm run test` passed four tests. A sandbox frontend build could not parse the TypeScript subprocess output; the outside-sandbox build passed. The copied logo matches the frontend asset byte-for-byte and is included in the packaged jar. No live email or inbox rendering was attempted because no designated test teacher account was provided for this change. Existing database records were not modified.

## Inventory/reporting upgrade audit (14 December 2026)

- Inspected migrations, material/request services, inventory, history, teacher picker, notifications, current tooling and the live materials table read-only. See `INVENTORY_UPGRADE_AUDIT.md` for findings and a safe migration direction.
- One local PDF yields 132 unique materials with the stated category counts, but its header says Donation. The other requested PDF is missing locally and from connected Drive search. Catalog import is blocked until both reports can be compared; no names, stock quantities or sources were invented.
- Existing live stock is 46 units across three legacy materials. Its source remains unknown. No live database changes were made.
- Added an additive V6 migration and matching material metadata for category, budget code, description and image filename. Added authenticated image reading and admin-only upload, replace and remove with decoded-content checks, a 5 MB limit and persistent upload directory. The teacher material API still omits stock and now includes only identification metadata and an image URL.
- Reworked the teacher material picker with search, category filters, 12-item pages, image placeholders and a selected-material summary. Added inventory thumbnails, metadata editing and image controls; existing stock adjustment, request, decision, email and inventory deduction logic were left intact.
- Verification: `./mvnw verify` passed 40 tests, zero failures and three MySQL integration tests skipped. The image tests cover valid storage, invalid content, WebP decoder availability and replacement/removal cleanup after commit. `npm run test` passed four tests. `npm run build` passed outside the sandbox. Enabling the three MySQL tests failed before migration because the configured `material_test` account was denied access to the dedicated test schema. No migration was applied to the live database, no catalog rows were imported and no emails were sent.
- Remaining phases: compare the missing second PDF; verify V6 in an isolated MySQL schema; import the exact catalog; source-based Costing/Donation/Unclassified balances, decimal quantities, allocations and history; analytics; Excel and PDF reports; integration tests. Do not start this code against the live schema until a backup and migration test are complete.

## Follow-up audit and reporting slice

- Confirmed by read-only SQL that the live schema still has 3 materials and Flyway V5 as its latest applied version. No backend or frontend process was listening on the normal local ports. The working tree has no OTP code, so the running PSE email/OTP deployment appears to be elsewhere.
- Added an admin-only reporting overview API using real database queries for current material counts and reorder candidates, period request status counts, period stock movement counts and most requested materials. Date boundaries use Asia/Phnom_Penh. Added its route and sidebar link. Source data remains explicitly unavailable.
- `./mvnw verify` passed 40 tests with 3 MySQL tests skipped; `npm run test` passed 4; `npm run build` passed with `/admin/reports` included. See `INVENTORY_UPGRADE_STATUS.md` for all twelve requirement statuses. The actual running application was not verified because it is not present in this workspace and the isolated test account is rejected.

## SMTP startup repair after V6

- The fresh startup failure occurred in `EmailSettings`: `SMTP requires the Gmail sender, App Password, and SoB Administration from address/name.` The root `.env` had `MAIL_FROM_NAME="SoB Administration"`; Spring's properties import kept those quote characters, so the exact display-name check failed. The configured Gmail username, password presence and from-address comparison were otherwise correct.
- Removed only the surrounding quotes from the ignored local `.env`. Cleared exported `EMAIL_MODE=RESEND` and `EMAIL_TEST_MODE=true` for startup, allowing the intended root `.env` values (`SMTP`, direct recipients) to take effect. No credential, email recipient or notification code was changed.
- Flyway V6 had already been applied during the preceding startup attempt; a read-only schema check confirmed V6 success and its four material columns. The backend now starts on 8080 and `/api/health` returns HTTP 200 with `UP`. `./mvnw verify` passed. No emails were sent, and the catalog still contains only the three existing materials.

## Reports dashboard redesign

- Added filtered chart series and six responsive Recharts views, compact KPIs, prior-period comparisons, rule-based insights and an attention table. A selected material's consumption uses its own unit; cross-material demand and activity use counts. Costing/Donation remains unavailable because the schema has no source records.
- Added real combined Excel and PDF export endpoints using the same report response and filters. Export tests open both file formats and verify spreadsheet formula text is escaped. `./mvnw verify`, `npm run test` and `npm run build` passed. Authenticated browser verification is blocked by the current admin password differing from the bootstrap value; no account was modified. The user-owned 8080 and 3000 processes were not stopped or replaced.

## UI board completion work (17 December 2026)

- Updated the six requested pages: the material form now has a two-column layout and compact selected-material rows; admin login has password visibility; request list has server-side search and date filters plus position and department; details have a clearer requester and availability layout; inventory has a status filter and stock preview; stock history has server-side search, movement type and date filters.
- Added read-only admin list and movement query parameters in the backend. They use prepared SQL parameters and Phnom Penh calendar boundaries converted to UTC. No database schema, stock decision, authentication or email delivery behavior changed.
- Verification: frontend `npx tsc --noEmit` passed, `npm run test` passed 4 tests, and `npm run build` passed outside the sandbox. Backend Java 21 `./mvnw verify` passed 42 tests, with 3 configured MySQL tests skipped. The new repository test checks request filter SQL, fields, pagination arguments and date boundaries. No ESLint script is configured.
- Authenticated browser interaction, visual checks at mobile/tablet/desktop sizes, live database results and email rendering were not verified. The current admin credentials are unavailable in this session. The design board's email previews are not implemented as UI panels because the existing API exposes notification status but not rendered email content; a backend preview endpoint would be needed to show the actual template without fabricating it. User-visible stock amounts remain excluded by the confirmed requester privacy requirement.

## Three remaining request services (17 December 2026)

Implemented canonical form definitions, schema migration V7, server validation, requester submission, dedicated admin dashboards/details, final decisions/history, Excel export, and existing SMTP/Resend notification integration. Enabled homepage and sidebar links. Frontend and backend unit checks pass. Local MySQL is not running, so the database migration and authenticated submit -> save -> decide -> email workflow could not be exercised end to end. The Figma board has no dedicated new-service screens; the pages use the approved Material Request styling and original public forms. Production delivery still depends on the configured email mode and credentials; provider acceptance does not prove inbox delivery.

## Admin service sidebar (24 December 2026)

- Reused the Material Overview navigation pattern across all four services, with shared active states, animated disclosure panels, and route-based expansion. Added links to existing service dashboard sections and retained the desktop resize controls, icon rail, and mobile drawer.
- Java 21 `mvn verify` passed with 46 tests passing and three MySQL integration tests skipped. Local MySQL was unavailable. Frontend `npm run test` passed four tests, and `npm run build` passed outside the sandbox after its TypeScript subprocess output could be read.
- Chromium with fixture API responses verified all 12 service links, direct request-detail visits, active states, browser history, the desktop icon rail and compact mode, and the 375px mobile drawer. Live authenticated browser verification was unavailable without the local database.

## Teacher account and material form update (25 December 2026)

- The admin teacher form now submits name and email only. The backend generates a temporary password, stores a BCrypt hash, and uses the existing SMTP or Resend client for direct delivery. A failed provider call returns a safe error and rolls back account creation. LOG and test-recipient modes reject account creation so a credential cannot be routed elsewhere or falsely reported delivered.
- Added a teacher-only My Account page and session-bound password update API. The material request form now stacks its sections and places Submit request in a bordered footer.
- Assumption: account creation confirms provider acceptance, not final mailbox delivery, because the existing providers do not give synchronous mailbox-delivery confirmation.
- Verification: Java 21 `mvn verify` passed; frontend `npm run test` passed (2 files, 4 tests); TypeScript `tsc --noEmit` passed; elevated `npm run build` passed. The standard sandbox build initially failed before compilation because Next.js could not create a stream file descriptor for its TypeScript child process.
- Live API-to-MySQL and provider delivery checks remain unfinished: the configured test-schema account received MySQL access denied on a read-only `SELECT 1`, and no production account email was sent during development. Provider acceptance and failure paths are covered by unit tests; database rollback and the full request path remain unverified against MySQL. The user requested a commit only if all checks pass, so this change is not committed.


## Teacher credential delivery and first-login repair (25 December 2026)

- Identified the blocker: `TeacherWelcomeEmail.available()` rejected all nonproduction and all `EMAIL_TEST_MODE=true` runs before invoking the already-configured Gmail SMTP client. Credential delivery now uses the existing provider directly, with an independent exact-address allowlist for development/staging and `@pse.ngo` restriction for production. Existing request-notification routing is unchanged.
- Added additive V8 `must_change_password` (false for existing users), first-login API gate, frontend redirect to My Account, and admin resend of fresh temporary credentials. A failed provider call rolls back the insert or password change. The existing manual reset endpoint also marks a password change required.
- Java 21 `mvn verify`, frontend `npm run test`, and elevated `npm run build` passed. SMTP calls in tests are mocked; no real email or live database record was created. The three MySQL integration tests remain skipped under the current test-schema access limitation. A live provider acceptance check and V8 migration against the dedicated test schema remain unfinished.

## Teacher creation validation diagnostic (25 December 2026)

- The name `somnangdara` and address `dara.somnang020@gmail.com` pass the current two-field `NewTeacher` Bean Validation DTO; no password field is required in this checkout. The admin Teachers UI now displays the backend's field-specific validation errors and trims the submitted name/email so a generic validation message does not hide the actual failing field.
- Local `main` contains the credential-delivery fix but is one commit ahead of `origin/main`. A deployed frontend/backend version mismatch is possible; the running site's URL and backend response fields are needed to confirm it. No live account or email was created during this diagnostic.


## Teacher credential recipient and template update (25 December 2026)

- Superseded the earlier mandatory `@pse.ngo` and test-address allowlists: valid email domains are accepted by default, with optional `TEACHER_ALLOWED_EMAIL_DOMAINS` for future exact-domain restrictions. Existing admin authorization, duplicate-email protection, BCrypt hashing, first-login password change, and transactional resend remain.
- Credential email now uses the requested subject, teacher name, exact entered address, temporary password, sign-in link, and SoB signature. HTML escapes teacher-provided text. Gmail SMTP delivery uses the existing client and does not reroute to request-notification test recipients.
- The controller already accepts only `fullName` and `email`; the existing DTO validation test covers those fields without an admin password. A running backend with an older `password` requirement must be updated separately. No KOOMPI deployment or database records were changed.
- Verification for this update: Java 21 `./mvnw verify` passed (64 tests, zero failures, three existing MySQL integration tests skipped); frontend `npm run test` passed four tests and `npm run build` passed. Unit tests mock SMTP and Resend; no real credential email or MySQL record was created. The running KOOMPI service was not modified or redeployed, so its backend version and live delivery remain unverified.

## Admin teacher removal and password reset actions (25 December 2026)

- The Teachers page now shows Delete and Reset password actions. Reset password uses the existing generated temporary password and direct email endpoint; it invalidates the old password only when provider delivery succeeds. Delete deactivates and hides the teacher while preserving the user row, unique email and historical references.
- Added V9 `users.deleted_at` and restricted listing, activation, manual reset and credential resend to accounts without that marker. Existing teacher sessions lose access to protected APIs through the current active-account check. No live account or database record was changed.
- Verification: backend `./mvnw verify` passed (66 tests, zero failures, three existing MySQL integration tests skipped); frontend `npm run test` passed four tests and `npm run build` passed outside the sandbox. The sandbox build hit its known TypeScript child-process file-descriptor restriction. V9 was not applied to a live or dedicated test schema; deployment should apply it through Flyway before serving these API changes.

## Teacher password minimum (26 December 2026)

- Teacher self-service password changes and admin manual password resets now accept six or more characters, with the existing 72 UTF-8 byte maximum. The My Account form enforces and explains the six-character minimum. Generated temporary passwords remain unchanged.
- The feature branch was updated with current `main`; its admin sidebar and teacher account documentation were both retained. Java 21 `./mvnw verify` passed (68 tests, zero failures, three MySQL integration tests skipped). Frontend `npm run test` passed four tests and `npm run build` passed outside the sandbox after the known TypeScript subprocess error inside it. No live database or email operation was run.

## Branch workflow (26 December 2026)

- The stakeholder requested `main` as the sole working branch. `main` was fast-forwarded to include the verified password change and the existing sidebar work. Future implementation uses `main`.

## Event, archive and copying module work (26 December 2026)

- Replaced hash-only service submenu destinations with dedicated overview, requests and reports URLs, plus event calendar, archive file management/history and copying history. The shared PSE sidebar and Material Management pages remain in place.
- Updated canonical requester forms from the verified form evidence. Event details are structured, transportation and letters are conditional; archive branches and declarations are retained; copying shows provisional sheet/side totals without stock deductions. Existing JSON answers are preserved.
- Added server-filtered service lists, SQL-backed analytics, detailed Excel request exports, archive document/movement APIs and additive V10. V10 applied to a fresh disposable MySQL 8.4 test schema. An isolated integration test exercised all three submissions, approvals, archive IN/OUT/RETURNED/DISPOSAL state transitions, analytics and XLSX creation. The existing live schema and KOOMPI deployment were not changed.
- Open decisions: whether students receive direct accounts or teachers submit on their behalf; whether copying counts refer to physical sheets. Direct SMTP delivery, authenticated browser flows and mobile interaction still need verification. The temporary MySQL test instance has no connection to production.
- Verification: Java 21 `./mvnw verify` passed 73 tests with zero failures and zero skips against the isolated MySQL schema. Flyway V1–V10 applied there. `npm run test` passed four tests; `npm run build` passed with all service submenu routes. The MySQL test health probe needed external SMTP health checking disabled; no SMTP send was made. No live application database or KOOMPI deployment was changed.
- Dedicated reports now export request rows, grouped analytics and, for archive reports, physical movement history in separate Excel sheets. The integration test opens the report workbook and checks its data sheets. All 13 service submenu URLs returned HTTP 200 from the local Next.js server; authenticated browser interaction was not exercised because the running backend uses a separate existing database and the new migration was deliberately not applied to it.

## Material request status-aware hover preview (26 December 2026)

- The admin Material Requests table now loads current request details in a hover/focus card. Pending requests offer Approve, Delay and Reject; Delayed requests offer Approve and Reject; Approved and Rejected requests show the saved outcome. Shortage data disables approval in the preview, while the existing server decision transaction still rechecks stock.
- Action buttons open native confirmation dialogs with the existing Phnom Penh pickup validation, delay availability date and 5–500-character reasons. A dialog keeps the preview mounted while the administrator interacts with date and text controls. Hovering or opening a dialog never saves a decision; only Confirm calls the existing endpoint. A successful response refreshes the list in place. Email delivery continues through the unchanged after-commit notification flow.
- Verification: Java 21 `./mvnw verify` passed 73 tests with four MySQL integration tests skipped; `npm run test` passed seven tests; the frontend production build passed. No authenticated browser decision or real email was sent during this UI change.

## Shared quick request preview (26 December 2026)

- Replaced the Material-only hover implementation with one shared portal-based `RequestPreview` for Material, Event Support, Archived File and Copying request lists; dashboard recent requests; material and service overviews; Event Calendar; and linked request history. Calendar and history movement previews remain read-only. A View link opens the preview after 500 ms of continuous hover, switches after 450 ms, closes after a 300 ms delay and 150 ms fade, and still navigates to the full details page when clicked. Positioning follows the View link and adjusts to viewport edges. Keyboard focus opens the card, and reduced-motion settings suppress the visual animation.
- Previews fetch current request details, display module-specific fields, final-decision information and notification status. Pending Material requests retain Approve, Delay and Reject; Delayed Material requests retain Approve and Reject. The three service modules retain their existing Pending Approve/Reject workflow because those APIs do not support Delay. Confirm dialogs preserve stock checks, Phnom Penh pickup validation, reason validation and existing decision endpoints. Confirmed decisions refresh the affected list and counts without navigation. No backend, database or SMTP code changed.
- Verification: Java 21 `./mvnw verify` passed 73 tests (four existing MySQL integration tests skipped); `npm run test` passed 15 tests; `npm run build` passed. An isolated headless Chrome smoke test against a mock API checked four modules and four displayed statuses, 500 ms open/cancel, 450 ms switching, close delay, placement, one-open behavior, dialogs without hover submission, confirmed response refresh, View navigation, dashboard, overviews, history, calendar, mobile placement and reduced motion. It used no application records or email. Live authenticated browser and SMTP delivery were not exercised.
