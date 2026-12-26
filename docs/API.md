# HTTP API

Requests use the same-origin `/api` prefix and JSON. The table records the current handlers. List handlers accept page and size and currently return arrays without a total count. The requester picker retrieves active material names and units only. Inventory quantities are available through admin endpoints.

| Method and path | Access | Payload and result |
| --- | --- | --- |
| `GET /api/health` | Public | Health status only. Returns 200 when healthy and 503 when down. |
| `GET /api/auth/csrf` | Public | Issues the CSRF cookie and returns its token. |
| `POST /api/auth/login` | Public | Email and password. Establishes a requester session and returns the current user. |
| `POST /api/admin/auth/login` | Public | Email and password for the admin session. Rejects teachers with the generic credential error. |
| `POST /api/auth/logout` | Signed in | Ends the current session. |
| `GET /api/auth/me` | Signed in | Current user's ID, name, email and role. |
| `GET /api/materials` | Teacher or admin | Active material IDs, names and units only. No stock fields. |
| `POST /api/material-requests` | Teacher or admin | Original answers and items with material ID and positive quantity. Submission does not require available stock. Returns the new ID and derived reference. |
| `GET /api/admin/material-requests` | Admin | Newest-first list filtered by status, requester name or request ID (`search`), Phnom Penh local `from`/`to` dates, page and size. Rows include submitted `you_are` and `section` for the admin list. Filters apply before pagination. |
| `GET /api/admin/material-requests/{id}` | Admin | Request, answers, requester, decision, delay reason and date, items with current stock and shortage, scheduled pickup time and notification status. |
| `POST /api/admin/material-requests/{id}/approve` | Admin | Takes `{ pickupAt, instructions? }` as a local date-time in Asia/Phnom_Penh. Requires a future pickup time and accepts Pending or Delayed, rechecks stock, and commits the schedule, approval, inventory deduction and notification together. |
| `POST /api/admin/material-requests/{id}/delay` | Admin | Takes `{ reason, expectedAvailability }`. Changes Pending to Delayed without touching stock and queues a notification. |
| `POST /api/admin/material-requests/{id}/reject` | Admin | Takes `{ reason }` and rejects Pending or Delayed without touching stock. |
| `POST /api/admin/material-requests/{id}/notifications/{notificationId}/retry` | Admin | Retries the selected notification without changing the decision; Sending claims younger than two minutes and Sent records are skipped. Expired provider idempotency windows are blocked. |
| `GET /api/admin/materials` | Admin | Paged inventory entries. |
| `POST /api/admin/materials` | Admin | Creates a material from name, unit, threshold and initial stock. |
| `PUT /api/admin/materials/{id}` | Admin | Updates name, unit, threshold and active status. |
| `POST /api/admin/materials/{id}/stock-adjustments` | Admin | Takes type, signed quantity change and reason. Types are RESTOCK and ADJUSTMENT. |
| `GET /api/admin/materials/{id}/movements` | Admin | Paged movement history for one material. |
| `GET /api/admin/materials/movements` | Admin | Paged movement history across materials. Optional `materialId`, material/movement/request ID `search`, `movementType`, and Phnom Penh local `from`/`to` dates apply before pagination. |
| `GET /api/admin/teachers` | Admin | Paged teacher account array. |
| `POST /api/admin/teachers` | Admin | `{ fullName, email }` creates a teacher and emails a generated temporary password. |
| `PATCH /api/admin/teachers/{id}` | Admin | `{ active }` activates or deactivates a teacher. |
| `DELETE /api/admin/teachers/{id}` | Admin | Revokes access and hides the teacher from the list; retains the account row for request history. |
| `POST /api/admin/teachers/{id}/reset-password` | Admin | `{ password }` changes a teacher password and clears a login lock. |
| `GET /api/admin/dashboard/summary` | Admin | Counts by request status and low-stock count. |

Handled business and validation errors use `application/problem+json` with a machine-readable `code`. Bean Validation errors carry an `errors` field map. Stock conflicts currently include only a message, not structured shortages. Approved and rejected requests return 409 on further decisions. Delayed requests can later be approved or rejected. A second delay returns 409. Authentication and authorization failures return 401 and 403 respectively. Mutation calls require the `X-XSRF-TOKEN` header from the `XSRF-TOKEN` cookie.

`GET /api/admin/material-requests/email-settings` exposes mode, test mode and the test recipient to admins only, never credentials. Details include the full notification history with IDs, provider IDs, attempts, safe failures and timestamps. Availability dates are required and cannot be in the past. Instructions are optional, trimmed and limited to 2000 characters.

### Teacher account updates

- `POST /api/admin/teachers` (admin): `{ "fullName": "...", "email": "..." }`. Generates and emails a temporary password; returns `{ "id": 1 }` only after provider acceptance. Returns 409 for duplicate email, 503 when direct email is unavailable, or 502 if provider delivery fails. Never returns the password.
- `POST /api/account/password` (teacher session): `{ "currentPassword": "...", "newPassword": "...", "confirmPassword": "..." }`. Returns 204 on success. The account is identified by the session, with no user ID in the request.

### Teacher credential resend and first login

- `POST /api/admin/teachers/{id}/resend-credentials` (admin): generates a fresh temporary password, updates the existing teacher hash and first-login flag, and sends to the stored email. Returns 200 only after provider acceptance; 502 rolls back the hash update. The password is never returned.
- The Teachers page labels this action **Reset password**. `DELETE /api/admin/teachers/{id}` marks the account inactive and deleted; repeat deletion returns 404. Deleted teachers cannot be activated or sent new credentials.
- `GET /api/auth/me` and login responses include `mustChangePassword`. A teacher with this flag may use `/api/auth/me`, `/api/auth/logout`, `/api/auth/csrf`, and `POST /api/account/password`; other authenticated APIs return 403 `PASSWORD_CHANGE_REQUIRED` until the password is changed.

### Event, archive and copying services

- `GET /api/service-requests/{code}/form` and `POST /api/service-requests/{code}` return the verified form definition and submit session-bound answers. Event date/time/venue/participants are structured. Archive email and name come from the session. Copying preserves separate original, single-sided and double-sided quantities. Codes: `event-support`, `archived-files`, `copying`.
- `GET /api/admin/services/{code}/summary`, `GET /api/admin/services/{code}/analytics`, and `GET /api/admin/services/{code}` provide real status counts, grouped metrics and paged rows. List filters include status, search, submission dates, event dates, event type, archive request/filing/academic year, and copying role. `GET /api/admin/services/{code}/export.xlsx` exports matching rows and their complete form answers.
- `GET /api/admin/services/{code}/report.xlsx` exports all service request rows and analytics; the archive report also includes physical file movements.
- `GET /api/admin/services/{code}/{id}` and `POST /api/admin/services/{code}/{id}/decision` retain the final approve/reject workflow and stored requester email snapshot. Decision notifications continue through the existing SMTP/Resend service and configuration.
- `GET /api/admin/archive/documents` lists physical documents and derived retention flags. `GET /api/admin/archive/movements` lists append-only movement history. `POST /api/admin/archive/movements` takes `{ requestId, documentReference?, confirmDisposal? }`; it requires an approved archive request, validates document state and requires manual confirmation for disposal. All archive administration uses server-side admin authorization.
