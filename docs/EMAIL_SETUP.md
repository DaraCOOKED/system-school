# Resend email and decision workflow

This update extends implementation phases 7, 9 and 10 in the existing application. No new dependencies were added. REST delivery replaces the previous SMTP path. Next.js still calls only the same-origin Spring API.

## Configure the backend

Revoke the API key shared in the task and generate a replacement. Never paste keys into source, frontend variables, screenshots or logs.

Edit **the repository-root `.env`**, beside `.env.example` (absolute path `/home/daracracker/Documents/project/sob-request-system/.env`). Spring Boot's dev profile imports it when started from `backend/`. Preserve the existing database and account settings; add or update:

```dotenv
EMAIL_MODE=RESEND
RESEND_API_KEY=replace-with-your-new-key
RESEND_FROM_EMAIL=SoB Administration <onboarding@resend.dev>
RESEND_TEST_EMAIL=dara.somnang.dev@gmail.com
EMAIL_TEST_MODE=true
```

Use unquoted values: this file is imported as Java properties by Spring, rather than shell dotenv. `.env` and other local environment files are already ignored by Git; `.env.example` contains placeholders only. Never add a `NEXT_PUBLIC_` credential. Remove any obsolete `MAIL_MODE=LOG` line where possible; `EMAIL_MODE=RESEND` takes precedence over it. Restart the backend after changing settings. The root `.env` is imported only with the `dev` profile and is not exported to the shell. OS environment variables override the file. LOG is the safe default and sends nothing; it leaves notifications Not sent and does not claim provider acceptance.

Test mode forces `SoB Administration <onboarding@resend.dev>` and routes every notification exclusively to `RESEND_TEST_EMAIL`, preserving the account email snapshot on the request and notification. Subjects begin `[TEST]`. Use an address permitted by your Resend account's sandbox restrictions (normally the account owner's address). No verified PSE domain is needed. The admin sees the mode and configured test recipient.

## Start

```bash
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

In a second terminal:

```bash
cd frontend
npm run dev
```

Open http://localhost:3000. Existing database and admin configuration must be valid. Flyway applies V5 on backend startup; do not edit already applied V1–V4 migrations.

## Demonstrate

1. Sign in as a teacher and submit multiple materials. Positive whole quantities above stock remain allowed. The account email is saved by the server; requester pages and APIs do not reveal stock.
2. Sign in at `/admin/login`; open Material Requests and a pending request. Confirm the test-recipient banner before delivery testing.
3. Approve: enter a future pickup date and time in Phnom Penh, optionally add instructions, and confirm. Insufficient stock gives an explanation and prevents confirmation. The server rechecks under locks. Approval deducts once and records movements.
4. Delay another request: enter your own 5–500-character reason and a required availability date today or later. Confirm. No stock changes or reservation occur. The date is an estimate. Later approve or reject this delayed request; the new decision produces a separate notification.
5. Reject another request: enter your own 5–500-character reason. Confirm. Stock remains unchanged. Approved and rejected requests are final.
6. A successful decision message confirms the saved decision. The separate notification history shows Not sent, Sending, Sent to provider or Failed, provider ID and acceptance time. Sent to provider does **not** mean Delivered.
7. To simulate failure, use an invalid replacement API key in development, restart, and decide a new request. The decision and stock remain saved. Restore the correct key and restart, then click Retry email on that specific notification. Do not submit another decision. Check the test inbox for schedule, actual reasons, multiple materials and Khmer characters.

All automated email tests mock Resend. No real delivery was performed during implementation. Manually inspect real test-recipient emails on mobile and desktop clients; HTML uses a fluid 600px table, inline CSS, UTF-8 and a plain-text alternative. No public authorized logo URL was available, so emails use the School of Business text header rather than a broken/private image link.

## Reliability

Each decision creates a unique notification inside its database transaction. An async after-commit listener claims it in a separate transaction, commits Sending, then calls `POST https://api.resend.com/emails`. A successful API response stores its message ID and timestamp. Failure updates only the notification and uses a safe error message; provider bodies and credentials are not logged.

Each row has a UUID idempotency key and a saved provider payload. Retries reuse both, even after account details change. Concurrent claims serialize on the notification row; Sent rows cannot be sent again. A Sending row can be recovered after two minutes (the HTTP timeouts are 5 seconds connect and 15 seconds read). Pending rows left by a crash can also be retried in admin details. There is no background recovery scheduler.

Resend retains keys for 24 hours. This application conservatively blocks retries 23 hours after the first attempt; reconcile acceptance in the Resend dashboard before taking further action. It never generates a fresh key to bypass this guard. Changing the test recipient cannot reroute a frozen retry payload; an incompatible payload fails safely. See [Resend idempotency](https://resend.com/docs/dashboard/emails/idempotency-keys) and [send API](https://resend.com/docs/api-reference/emails/send-email).

## Production handoff

PSE IT must verify the official sender domain in Resend and configure its DNS records. Supply backend environment variables through the deployment secret manager: `EMAIL_MODE=RESEND`, `RESEND_API_KEY`, `RESEND_FROM_EMAIL=SoB Administration <official-address@verified-domain>`, and `EMAIL_TEST_MODE=false`. Run with the `prod` Spring profile and HTTPS. Live recipients are blocked outside prod. No frontend changes are needed. Reconcile outstanding test notifications before switching modes; their frozen payloads retain the original routing.

Delivery webhooks, automatic retries and a reconciliation UI are outside this change. Old SENT records without a provider message ID are marked as unconfirmed legacy records in the UI.

## Changed files

- Backend notification: new `EmailSettings.java`, `ResendEmailClient.java`; updated `NotificationController.java`, `NotificationService.java`, `NotificationTemplate.java`, `config/MailSafetyGuard.java` and `application.yml`.
- Backend requests: updated `RequestController.java`, `RequestService.java`, `RequestRepository.java`.
- Migration: new `V5__resend_notifications.sql` adds requester email snapshots and approval instructions; adds Sending status, provider ID, immutable payload, UUID idempotency key and first-attempt timestamp. Existing records and prior migrations are retained; existing request emails are backfilled from accounts.
- Frontend: updated `app/admin/requests/[id]/page.tsx` with decision inputs, native accessible modal focus/Escape handling, submission guard, test banner, notification history, polling and per-notification retry.
- Tests: updated notification service/template and request service tests; new Resend REST contract, decision authorization and MySQL decision workflow tests.
- Configuration/docs: `.env.example`, README, architecture, API, database, requirements, plan, progress, user flow and this guide. `.gitignore` already excludes secrets and needed no change.

## Teacher welcome credentials

Admin teacher creation and credential resend send directly to the teacher account address through the selected SMTP or Resend provider. Production allows only `@pse.ngo` addresses; development and staging allow only exact addresses in `TEACHER_TEST_EMAIL_ALLOWLIST`. `EMAIL_TEST_MODE` continues to control request notifications but never redirects credentials. LOG mode returns 503. Provider rejection returns 502 and rolls back account or password changes. The UI confirms provider acceptance, not final mailbox delivery. Temporary credentials are not stored in notification payload tables or returned by the API. New and resent credentials require a password change before using request services.
