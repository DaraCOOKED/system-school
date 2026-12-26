# Requirements

The client is PSE Institute's School of Business. Teacher NAY Sreyroth is the sole approver and stakeholder for this project.

## Confirmed

| Ref | Requirement |
| --- | --- |
| CR-1–3 | Separate requester and admin sides. The homepage contains the PSE branding, a title and description, four request cards, and an Admin icon. Only Material Request is active. Its page preserves the original Google Form questions. |
| CR-4–6 | Authorized teachers and the administrator submit multiple distinct inventory materials with separate, validated quantities. Stock is fetched live. |
| CR-7–9 | Statuses are Pending, Delayed, Approved, and Rejected. Only the administrator decides, with reasons required for delay and rejection. The Admin icon opens a separate admin sign-in page. |
| CR-10–12 | Notify the requester on a decision, include the rejection reason where applicable, and include the scheduled pickup date and time on approval. Deduct stock only on approval. Use PSE blue and white branding with the logo. |
| CR-13 | Suppliers, purchasing, payments, multi-level approval, delegation, other request systems, requester registration, WebSockets, and editing or cancelling requests are outside this project. |

The interface is in English with Khmer text support. Store UTC timestamps and display them in Asia/Phnom Penh. Support desktop and mobile layouts, visible focus, and WCAG AA contrast for text.

## Approved interface reference (11 December 2026)

The stakeholder approved `references/ui-board.png` as the visual reference for all ten illustrated screens. Recreate the interface with components and real application data, using Navy Blue `#024A6C`, Orange `#F58220`, Light Blue `#75CDD1`, and Chenda Blue `#006FBA`. The image is not a page background and its sample names, counts, dates, and materials are not application data.

The admin Dashboard is a service landing page. Material Overview has its own route and shows request and inventory data. The admin sidebar has Dashboard; an expandable Material Overview group with Overview, Material Requests, Inventory Management, and Stock History; the three coming-soon services; and Logout. Teacher management remains accessible as an admin utility. Stock History lists actual database movements. All pages need responsive layouts and shared spacing and components. The existing form questions and server-backed request, decision, and stock behavior remain in force.

## Proposed defaults in use

- One users table supports TEACHER and ADMIN. Admin provisions teacher accounts. Email and password are a demonstration sign-in approach. The application will not provide self-registration or institutional single sign-on in this scope.
- Requester identity is read-only and comes from the account. Admin can submit requests.
- Pending requests do not reserve stock. Submission validates positive quantities without restricting them to stock. Approval checks and deducts stock under transactional row locks.
- Decision emails run after commit. Failed sends can be retried independently of the decision.
- References use `MR-{local year}-{ID padded to four digits}`. UI strings stay centralized for a later translation.
- Materials have a unit, low-stock threshold, and active flag. Deactivate materials to preserve history.
- The admin Teachers page supports list, create, deactivate, and reset password, with dev-only teacher seeds as the documented schedule fallback.

## Assumptions and open questions

- The exact original Material Request form questions were not supplied. The portal phase will mark the missing questions on the form and retain the requester and materials blocks. Add one column per confirmed additional question in a new migration. If the original form has a student class question, keep its exact form behind a single configuration until the stakeholder confirms a change.
- A PSE School of Business logo PNG was located in a local temporary asset directory and placed at `frontend/public/brand/pse-logo.png`. Confirm that it is the team-approved final asset before release.
- The administrator supplies a future pickup date and time in Asia/Phnom Penh when approving a request. Include that schedule in the approval notification. The production sender and reply details are open.
- The first boot of an empty database requires configured admin credentials. Development demo teachers are created only when a demo password is provided.
- Dependency versions use the verified stable Spring Boot 4.1 line, a matching Tailwind 4 release pair, and React 19 as permitted by the selected Next.js peer ranges. The development runtime follows Vitest's supported Node range.

The local font files are sourced from the installed Inter font in the workspace and the system's Noto Sans Khmer font. They are self-hosted through `next/font/local` to keep the build independent of Google Fonts network access.

## Original form evidence found in connected Drive

The two screenshots in the connected `03 - Material Request Screenshots` folder show these fields in order.

| Order | Exact wording visible | Type | Required | Handling |
| --- | --- | --- | --- | --- |
| 1 | `Requestor's name` | Short text | Yes | Read-only account name per PD-2. |
| 2 | `You are:` | Dropdown | Yes | `you_are`; exact options still needed. |
| 2.1 | `If you are a student, Please write your class.` | Short text | No | `student_class`; retained as instructed. |
| 3 | `Your section (SoB or FS, or Any department)` | Dropdown | Yes | `section`; exact options still needed. |
| 4 | `Material Request; you can write in Khmer Language or in English.` | Short text | Yes | Replaced by the multi-material picker per the specification. |
| 5 | `Other remarks; if you have.` | Short text | No | `other_remarks`. |

The screenshots show closed dropdowns, so their choices cannot yet be verified. Source files are `Material Request - 01.png` and `Material Request - 02.png` in the connected Drive folder. The original form link is `https://forms.gle/8XaMKQrieQfewLkh8`, found in `02 - SoB All Requesting Forms.pdf`. The browser tool could not open it. Requester email is supplied by the signed-in account and is not a question in the screenshots.

## Temporary choice handling

The stakeholder has not yet supplied the original options for the required `You are:` and `Your section (SoB or FS, or Any department)` dropdowns. As authorized on 11 December 2026, these answers will temporarily be free text with required, length-limited validation. Replace them with the exact options and server allowlists when supplied. This is a temporary deviation from the original option-preservation requirement.


## Updated material request form (11 December 2026)

The requester card shows the authenticated account name and email as a non-editable profile. Requester identity comes from the server session and is never accepted in the submission payload. Work Information contains a required `Position / Subject taught` text field, plus a required department choice of `School of Business (SoB)`, `Foundation Studies (FS)`, or `Other`. Selecting Other requires a department name, which is stored as the request's department. The student class question is removed from new submissions. The legacy nullable `student_class` database column remains for existing records and requires no migration.

For the December 2026 UI-board implementation, the admin list and details label the submitted `Position / Subject taught` answer as `Role / position`. This is the requester-supplied answer, not a separate account role. The screenshot's stock quantities remain hidden from requesters under the confirmed inventory-privacy requirement. The screenshot's username field is presented as email because the existing authentication contract accepts email only.

## Stakeholder workflow update

Teachers and staff can request positive whole quantities even above stock, including zero-stock materials. Requester APIs and pages expose only material identity and unit, never inventory figures. Admins see stock and shortages. Requests can move from Pending to Approved, Delayed or Rejected, and from Delayed to Approved or Rejected. Approved and Rejected are final. A delay requires an administrator reason, may include an expected availability date, does not affect stock, and is notified after commit. Approval still requires future pickup scheduling and sufficient stock under row locks. Partial fulfillment and automatic approval after restocking are excluded.

## Resend workflow update (14 December 2026)

The latest task authorizes Resend REST delivery in development exclusively to the configured test recipient, superseding the earlier blanket development-mail restriction. Requester submissions continue to accept positive quantities above stock, superseding the old AGENTS stock-on-submit wording. Delay availability is now required (today or later in Phnom Penh), superseding the earlier optional date. Approval instructions are optional, at most 2000 characters. Approval pickup must be future Phnom Penh local date/time. LOG sends nothing and must not claim provider acceptance.

Each decision has a separate immutable-on-first-send payload and UUID provider idempotency key. Because Resend's protection lasts 24 hours, retries stop conservatively after 23 hours pending manual reconciliation. No delivery confirmation is claimed without a webhook. The exposed API key must be replaced; no credential is committed. No approved public logo URL is known; branded text is used in email.

## Email configuration clarification (14 December 2026)

- `EMAIL_MODE=RESEND` is the preferred local and production setting. `MAIL_MODE` remains accepted for older deployments. When both appear, an explicit `EMAIL_MODE=RESEND` overrides an obsolete `MAIL_MODE=LOG`; other conflicting non-LOG values fail startup. A configured API key must never leave the backend in LOG mode. Test mode continues to send only to `RESEND_TEST_EMAIL` while retaining the requester's stored email.

## Gmail SMTP selection

- Gmail SMTP is selected with `EMAIL_MODE=SMTP`; the sender is `dara.somnang.dev@gmail.com`. Development sends require `EMAIL_TEST_MODE=true` and an explicitly supplied designated teacher address in `SMTP_TEST_EMAIL`. With test mode false under `prod`, send to each notification's stored requester email. Keep Resend selectable for later use.

## SMTP direct recipients

- `EMAIL_TEST_MODE=false` in SMTP mode sends to the saved requester email regardless of the Spring profile. The sender remains the configured Gmail account. Test mode still requires an explicit test recipient and redirects only while enabled.

## Branded notification content

- All three decision subjects omit the request ID, which remains in the body. The shared layout includes the frontend PSE logo embedded by CID for SMTP, PSE blue/white styling, status colors, and the fixed School of Business Administration footer. Approval pickup date/time are formatted in Asia/Phnom_Penh from the persisted UTC instant; missing pickup data must never render as null.

## Inventory upgrade assumptions awaiting confirmation

- The only available `STOCK REPORT_Material Request.pdf` contains a Donation header even though its filename suggests Costing. Treat its 132 rows as a reference for comparison, not an authorized import, until `STOCK REPORT_Material Request(1).pdf` is available. No PDF supplies quantities, prices, donors or product images.
- Existing stock has no verified Costing or Donation origin. Future source-based balances must keep it Unclassified until the administrator records a reconciliation. Manual allocation is the requested default; no Costing-first or Donation-first rule is assumed.
- `litter` and `Unit` in the available PDF appear to be spelling/case variants of `liter` and `unit`. Confirm the second PDF before normalizing any imported units. No historical unit or quantity is silently changed.
- Catalog metadata and image support do not grant teachers inventory visibility. Fractional kg/liter requests, source allocations and reports remain pending a coordinated inventory migration and isolated-database verification.

## Three request services (17 December 2026)

The current request supersedes CR-1/CR-13 for Event Support, Archived File, and Copying: all four homepage services are active. Original public forms were found through `02 - SoB All Requesting Forms.pdf` in connected Drive, with links `https://forms.gle/w3z9gcHBhMK2PwC48`, `https://forms.gle/CAqm3jsEbdDRxJey7`, and `https://forms.gle/Yr5h4v7G9MZPbKpN7`. The question labels, options, required flags and archive branches are stored in `backend/src/main/resources/forms/service-forms.json`; requester name is always read from the signed-in account. The local approved UI board illustrates the homepage cards for these services but contains no dedicated requester or admin screens, so those pages reuse the existing Material Request visual system.

Event transportation and letter processing are optional sections. Archive request type selects IN, OUT, RETURNED, or DISPOSAL; DISPOSAL uses the IN detail branch as in the original form. The provided forms specify submission data, not an operational fulfilment state machine, so admin decisions use final Pending -> Approved or Rejected transitions without stock changes. An optional approval response and required rejection reason are stored in history and included in the decision email. The original forms do not specify generated archive file references, transport booking, or copying job tracking; none are invented.

All three services use the existing two-hour session, CSRF, admin security, and dynamic email configuration. The notification recipient is the stored requester email when `EMAIL_TEST_MODE=false`; test mode redirects to the configured test address as documented above. An admin may retry failed/unconfirmed notifications within the existing conservative retry window.

Quick request previews reuse each module's saved decision workflow. Material requests support Pending -> Approve, Delay or Reject and Delayed -> Approve or Reject. Event, archive and copying requests currently support only final Pending -> Approved or Rejected decisions; a Delay button for these modules would require a confirmed business rule and backend transition. History links are read-only. The preview reads existing detail APIs and never sends a decision on hover.

## Admin service navigation (24 December 2026)

The sidebar presents Material Overview, Event Support, Archived File Request, and Copying Request as a single-open accordion. The current service opens when an admin follows a dashboard or request-detail link. Each service keeps its existing routes. The three shared service dashboards provide deep links to their overview, request filters, and summary counts. Event Calendar opens the event request submission-date filters. Archive Records and Request History open their service request tables, with decision history available from each request detail.

## Teacher account updates (25 December 2026)

- Admin enters only teacher full name and email. Spring Boot generates a 24-byte cryptographically random temporary password, encodes it with BCrypt, and emails it to the entered address. The password is never returned by the API.
- Teacher creation is available only with direct email delivery in the production profile with test routing disabled. LOG or test-routing modes return a service-unavailable error without creating an account. A provider failure rolls back the insert. Provider acceptance is the confirmation shown in the UI; mailbox delivery is not observable synchronously.
- Teachers can view their own identity through the existing session `/api/auth/me` endpoint and change their own password after current-password verification. Passwords must be at least 6 characters and at most 72 UTF-8 bytes, with matching confirmation.
- The material form uses full-width vertical sections and a separate action footer. Existing form questions and picker behavior remain unchanged.

## Teacher credentials and first login (25 December 2026)

- Admin-created teacher credentials use a random 24-byte temporary password, stored only as a BCrypt hash. A new teacher must change that password before using request APIs. Existing accounts default to no required change in V8; admin resend and manual reset set the requirement.
- Teacher credential recipients may use any valid email domain by default, including Gmail, Outlook, and PSE. A future production restriction can be set with `TEACHER_ALLOWED_EMAIL_DOMAINS` (comma-separated exact domains). Admin authorization remains required.
- Credential emails go to the teacher account address through the configured SMTP or Resend provider. Existing request-notification test routing is unchanged and is never used for credentials. Provider acceptance is reported accurately; mailbox delivery cannot be confirmed synchronously.
- Resend generates a fresh temporary password and updates the existing teacher row. A provider failure rolls back the password change, leaving the previous password valid. No password appears in API responses or logs.
- The admin Teachers page calls this action **Reset password**. Delete revokes a teacher's access and hides the account from the list while retaining its row, unique email, and historical references. Deleted accounts cannot be reactivated or reset through the admin endpoints.

## Service module completion (26 December 2026)

- The event form keeps the verified six event-type choices. Its originally combined required event-details answer is captured as required date, time, venue and participant count. Transportation is an explicit Yes/No branch; its original detail questions remain optional. Document support remains optional and may include several letter types. Existing event requests retain their original `eventDetails` JSON answer in details.
- The archive form retains the verified IN, OUT, RETURNED and DISPOSAL branches, filing choices, academic years and exact declarations. Requester name and email come from the authenticated account. The physical archive location is OBK1-015. Approval and physical movement are separate administrator actions; disposal needs explicit confirmation. Five-year retention is flagged for review 90 days before expiry, with no automatic disposal.
- Copying keeps the verified Student, Teaching staff and Non-teaching staff choices, conditional student class, and SoB/FS/Other choices. Original, single-sided and double-sided quantities remain separate whole numbers. Displayed sheet and printed-side totals are provisional UX calculations; no inventory deduction occurs.
- **Access decision pending:** the form supports a Student answer, but account roles are currently only TEACHER and ADMIN. Direct student sign-in requires an explicit account and access policy decision. The provisional copying quantity units also need stakeholder confirmation. The requester account remains the saved identity; the `role` answer does not grant a security role.
- The approved Figma-derived board in `references/ui-board.png` shows the shared visual language but no dedicated screens for these three services. Their admin pages use the existing design system.
