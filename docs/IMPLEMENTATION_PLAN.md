# Implementation plan

| Phase | Deliverable | Verification |
| --- | --- | --- |
| 1 | Repository, backend and frontend foundations, MySQL migrations, seed data, proxy and docs | Migration, both apps running and health through proxy |
| 2 | Design tokens, Latin and Khmer fonts, shadcn/ui, reusable states | Development style page and contrast checks |
| 3 | Request Services homepage, teacher sign-in shell and guarded form UI | Homepage scope and 375px layout |
| 4 | Live MySQL inventory picker and quantity validation | Real stock loads and multiple items validate |
| 5 | Sessions, CSRF, role enforcement and route guards | Admin routes deny anonymous users and teachers |
| 6 | Submit Pending requests, success reference, admin request list and details | Teacher submission appears for admin |
| 7 | Transactional approval and rejection, shortage checks and dialogs | Competing decisions preserve stock and history |
| 8 | Inventory, movements, and teacher management | Every stock change appears in movement history |
| 9 | Decision templates, log and SMTP modes, sending status and resend | One email per decision and failure recovery |
| 10 | Full verification, mobile and clean-clone checks, Postman collection and doc sync | Required test matrix and both builds |

After each phase, run backend `mvn verify` and frontend `npm run test` and `npm run build`, update the docs, commit, and report. Await the user's continuation unless a phase range has already been authorized.

The 14 December 2026 complete-workflow request authorizes the phase 7/9 decision and Resend integration plus phase 10 verification together, without intermediate phase stops. This is an extension of the existing implementation, not a restart of earlier phases. See EMAIL_SETUP.md and PROGRESS.md.
