# School of Business Material Request

## Workflow

- Read the relevant docs and inspect Git, the tree, Java 21, Maven, Node, npm and MySQL before modifying code. Report conflicts with existing code and preserve teammates' files and conventions.
- Work on `feat/material-request` in the phases in [the implementation plan](docs/IMPLEMENTATION_PLAN.md). Run `mvn verify` in `backend/` and `npm run test` plus `npm run build` in `frontend/` after each phase. Update the affected docs and commit before reporting. Stop after a phase unless the user named a range. Report real results and any unfinished checks.
- Follow confirmed requirements and documented defaults. Log assumptions in `docs/REQUIREMENTS.md` and blockers in `docs/PROGRESS.md`. Preserve actual form wording and options when supplied. Never invent questions.
- Ask before installing system software, destructive database commands outside the test schema, or adding a dependency outside the selected stack. Use exact stable versions and resolve peer conflicts without forcing npm. Never force-push, hard-reset, rewrite history, or delete branches.

## Backend rules

- Use Java records for DTOs, thin controllers, feature services and repositories. Keep business logic, authentication, authorization, database access and email in Spring Boot. Next.js uses only same-origin `/api` via the rewrite.
- Trust the session user for requester identity. Validate original questions and 1–20 distinct active materials with whole quantities in stock on submit. Snapshot material names and units. Pending requests do not reserve stock.
- Restrict every admin endpoint in Spring Security and use method authorization for decisions. Approved and rejected requests are final. Repeated decisions return 409 without side effects.
- Decide transactionally. Lock the request and then its materials in ascending ID order. Recheck stock and return shortages without changes when needed. Approval deducts once per item and records an append-only movement. Reject with a trimmed 5–500-character reason and leave stock alone. Lock materials for restock and adjustment. Every actual stock change records a movement in the same transaction. Never allow negative stock.
- Only one admin exists. Never allow endpoints to create or promote an admin. Inactive materials are excluded from new requests and retained in history.
- Save notification records with decisions and send after commit. Redelivery only changes notification state. Never send real email during development. Use UTC instants and display dates in Asia/Phnom Penh.

## Security and scope

- Use a two-hour HttpOnly session cookie with SameSite=Lax and Secure outside dev. Rotate the session ID at login. Keep SPA CSRF protection on with the XSRF cookie and header.
- Hash passwords with BCrypt. Use generic credential errors and lock accounts for 15 minutes after five failed attempts. Back every admin action with server authorization.
- Keep secrets out of source, frontend and logs. Use parameterized queries, Bean Validation, safe problem responses and escaped text. Expose only the Actuator health endpoint and use a schema-scoped database account.
- Keep code simple and readable in the approved stack. Do not add unrequested dependencies or features, fake authentication, overwrite unrelated work, or claim unrun checks passed.
