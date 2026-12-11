# Requirements

The client is PSE Institute's School of Business. Teacher NAY Sreyroth is the sole approver and stakeholder for this project.

## Confirmed

| Ref | Requirement |
| --- | --- |
| CR-1–3 | Separate requester and admin sides. The homepage contains the PSE branding, a title and description, four request cards, and an Admin icon. Only Material Request is active. Its page preserves the original Google Form questions. |
| CR-4–6 | Authorized teachers and the administrator submit multiple distinct inventory materials with separate, validated quantities. Stock is fetched live. |
| CR-7–9 | Statuses are Pending, Approved, and Rejected. Only the administrator decides, with a reason required for rejection. The Admin icon opens a separate admin sign-in page. |
| CR-10–12 | Email the requester on a decision and include the rejection reason where applicable. Deduct stock only on approval. Use PSE blue and white branding with the logo. |
| CR-13 | Suppliers, purchasing, payments, multi-level approval, delegation, other request systems, requester registration, WebSockets, and editing or cancelling requests are outside this project. |

The interface is in English with Khmer text support. Store UTC timestamps and display them in Asia/Phnom Penh. Support desktop and mobile layouts, visible focus, and WCAG AA contrast for text.

## Proposed defaults in use

- One users table supports TEACHER and ADMIN. Admin provisions teacher accounts. Email and password are a demonstration sign-in approach. The application will not provide self-registration or institutional single sign-on in this scope.
- Requester identity is read-only and comes from the account. Admin can submit requests.
- Pending requests do not reserve stock. Submission validates current stock. Approval checks and deducts stock under transactional row locks.
- Decision emails run after commit. Failed sends can be retried independently of the decision.
- References use `MR-{local year}-{ID padded to four digits}`. UI strings stay centralized for a later translation.
- Materials have a unit, low-stock threshold, and active flag. Deactivate materials to preserve history.
- The admin Teachers page supports list, create, deactivate, and reset password, with dev-only teacher seeds as the documented schedule fallback.

## Assumptions and open questions

- The exact original Material Request form questions were not supplied. The portal phase will mark the missing questions on the form and retain the requester and materials blocks. Add one column per confirmed additional question in a new migration. If the original form has a student class question, keep its exact form behind a single configuration until the stakeholder confirms a change.
- The approved PSE logo PNG has not been supplied at `frontend/public/brand/pse-logo.png`. Use the supplied fallback blue tokens until the approved asset can be sampled.
- Use generic approval wording until the stakeholder supplies pickup instructions. The email contact line is configurable and the production sender and reply details are open.
- The first boot of an empty database requires configured admin credentials. Development demo teachers are created only when a demo password is provided.
- Dependency versions use the verified stable Spring Boot 4.1 line, a matching Tailwind 4 release pair, and React 19 as permitted by the selected Next.js peer ranges. The development runtime follows Vitest's supported Node range.

The local font files are sourced from the installed Inter font in the workspace and the system's Noto Sans Khmer font. They are self-hosted through `next/font/local` to keep the build independent of Google Fonts network access.
