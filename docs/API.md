# HTTP API

Requests use the same-origin `/api` prefix and JSON. The table records the current handlers. List handlers accept page and size and currently return arrays without a total count. The inventory picker retrieves active materials and their current stock.

| Method and path | Access | Payload and result |
| --- | --- | --- |
| `GET /api/health` | Public | Health status only. Returns 200 when healthy and 503 when down. |
| `GET /api/auth/csrf` | Public | Issues the CSRF cookie and returns its token. |
| `POST /api/auth/login` | Public | Email and password. Establishes a requester session and returns the current user. |
| `POST /api/admin/auth/login` | Public | Email and password for the admin session. Rejects teachers with the generic credential error. |
| `POST /api/auth/logout` | Signed in | Ends the current session. |
| `GET /api/auth/me` | Signed in | Current user's ID, name, email and role. |
| `GET /api/materials` | Teacher or admin | Active materials with units and stock. |
| `POST /api/material-requests` | Teacher or admin | Original answers and items with material ID and quantity. Returns the new ID and derived reference. |
| `GET /api/admin/material-requests` | Admin | Newest-first list filtered by status, page and size. Search is not implemented. |
| `GET /api/admin/material-requests/{id}` | Admin | Request, answers, requester, items with current stock, decision, scheduled pickup time and email status. |
| `POST /api/admin/material-requests/{id}/approve` | Admin | Takes `{ pickupAt }` as a local date-time in Asia/Phnom_Penh. Requires a future pickup time and commits the schedule, approval, inventory deduction and notification together. |
| `POST /api/admin/material-requests/{id}/reject` | Admin | Takes `{ reason }` and commits rejection. |
| `POST /api/admin/material-requests/{id}/resend-email` | Admin | Retries a failed email or a pending email older than two minutes. |
| `GET /api/admin/materials` | Admin | Paged inventory entries. |
| `POST /api/admin/materials` | Admin | Creates a material from name, unit, threshold and initial stock. |
| `PUT /api/admin/materials/{id}` | Admin | Updates name, unit, threshold and active status. |
| `POST /api/admin/materials/{id}/stock-adjustments` | Admin | Takes type, signed quantity change and reason. Types are RESTOCK and ADJUSTMENT. |
| `GET /api/admin/materials/{id}/movements` | Admin | Paged movement history. |
| `GET /api/admin/teachers` | Admin | Paged teacher account array. |
| `POST /api/admin/teachers` | Admin | `{ fullName, email, password }` creates a teacher. |
| `PATCH /api/admin/teachers/{id}` | Admin | `{ active }` activates or deactivates a teacher. |
| `POST /api/admin/teachers/{id}/reset-password` | Admin | `{ password }` changes a teacher password and clears a login lock. |
| `GET /api/admin/dashboard/summary` | Admin | Counts by request status and low-stock count. |

Handled business and validation errors use `application/problem+json` with a machine-readable `code`. Bean Validation errors carry an `errors` field map. Stock conflicts currently include only a message, not structured shortages. An already-decided request returns 409. Authentication and authorization failures return 401 and 403 respectively. Mutation calls require the `X-XSRF-TOKEN` header from the `XSRF-TOKEN` cookie.
