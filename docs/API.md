# HTTP API

Requests use the same-origin `/api` prefix and JSON. Only the health check is implemented in Phase 1. The remaining contract below is planned. Paginated collections use page and size. The inventory picker will retrieve active materials and their current stock.

| Method and path | Access | Payload and result |
| --- | --- | --- |
| `GET /api/health` | Public | Health status only. Returns 200 when healthy and 503 when down. |
| `POST /api/auth/login` | Public | Email and password. Establishes a requester session and returns the current user. |
| `POST /api/admin/auth/login` | Public | Email and password for the admin session. Rejects teachers with the generic credential error. |
| `POST /api/auth/logout` | Signed in | Ends the current session. |
| `GET /api/auth/me` | Signed in | Current user's ID, name, email and role. |
| `GET /api/materials` | Teacher or admin | Active materials with units and stock. |
| `POST /api/material-requests` | Teacher or admin | Original answers and items with material ID and quantity. Returns the new ID and derived reference. |
| `GET /api/admin/material-requests` | Admin | Newest-first list filtered by status, search, page and size. |
| `GET /api/admin/material-requests/{id}` | Admin | Request, answers, requester, items with current stock, decision and email status. |
| `POST /api/admin/material-requests/{id}/approve` | Admin | Commits approval and inventory deduction together. |
| `POST /api/admin/material-requests/{id}/reject` | Admin | Takes `{ reason }` and commits rejection. |
| `POST /api/admin/material-requests/{id}/resend-email` | Admin | Retries a failed email or a pending email older than two minutes. |
| `GET /api/admin/materials` | Admin | Paged inventory entries. |
| `POST /api/admin/materials` | Admin | Creates a material from name, unit, threshold and initial stock. |
| `PUT /api/admin/materials/{id}` | Admin | Updates name, unit, threshold and active status. |
| `POST /api/admin/materials/{id}/stock-adjustments` | Admin | Takes type, signed quantity change and reason. Types are RESTOCK and ADJUSTMENT. |
| `GET /api/admin/materials/{id}/movements` | Admin | Paged movement history. |
| `GET /api/admin/teachers` | Admin | Paged teacher accounts. |
| `POST /api/admin/teachers` | Admin | Creates a teacher. |
| `PATCH /api/admin/teachers` | Admin | Deactivates a teacher or resets their password. Exact payload to be documented with the handler. |
| `GET /api/admin/dashboard/summary` | Admin | Counts by request status and low-stock count. |

Planned error responses use `application/problem+json` with a machine-readable `code`. Validation errors carry an `errors` field map. A stock conflict carries `shortages` with the material, requested amount and available amount. An already-decided request returns 409. Authentication and authorization failures return 401 and 403 respectively. Session and CSRF details will be added with Phase 5.
