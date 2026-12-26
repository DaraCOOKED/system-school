# Database

MySQL 8.x, InnoDB and utf8mb4. Database sessions and ORM timestamps use UTC. The dev schema is `pse_material_request`. The test schema is `pse_material_request_test`.

| Table | Relationships and constraints |
| --- | --- |
| `users` | Unique lowercase email, BCrypt password hash, role, activation, login lock fields and timestamps. A generated unique slot limits the schema to one ADMIN. |
| `materials` | Unique name, unit, active flag, non-negative stock and low-stock threshold, timestamps and optimistic lock version. |
| `material_requests` | Requester and optional decider reference users. Status supports PENDING, DELAYED, APPROVED and REJECTED. Delay reason, expected availability, delaying admin and time are retained when a delayed request is later approved or rejected. A consistency check protects status fields. Indexed by `(status, created_at)` and requester. |
| `material_request_items` | References a request and a material. Unique on request plus material. Positive quantity and name and unit snapshots. |
| `stock_movements` | References a material and performer and optionally a unique request item. Before and after totals are non-negative and must match the signed change. Adjustments require a reason. Append only. |
| `email_notifications` | References a request. One row per request and decision type with delivery status, attempt count, last error and timestamps. |

`V1` creates the shared schema. Dev-only `V1.1` inserts three zero-stock demo materials. After Flyway runs, the admin bootstrap creates the only administrator from environment credentials. The dev seeder adds initial stock and movements together, and creates sample teachers with BCrypt hashes when configured. A zero initial amount requires no movement because stock did not change.

Keep applied migrations intact. Use `V2` and later for shared changes. Original form columns are pending the exact stakeholder questions. Test and production load no development fixture migrations.

`V2` adds `you_are`, `student_class`, `section`, and `other_remarks` to `material_requests`. The fields remain nullable for records created before the original question schema is finalized. The requester name uses the account relation, and the materials question uses the item relation.

`V3` adds the UTC pickup time required on approval. `V4` expands both request and notification status enums with DELAYED, adds delay audit fields and an optional expected availability date, and replaces the decision consistency check without removing existing records. Delayed requests do not reserve or deduct stock.

`V5` backfills a requester email snapshot on existing requests and requires it for new requests, adds approval instructions, and extends notifications with Sending status, provider ID, persisted payload, UUID idempotency key and first-attempt time. Existing decision fields and records are retained. A key is unique per notification, including separate delay and subsequent final-decision notifications.

`V6` is an additive material metadata migration: nullable category, budget code, description and generated image filename, plus a category index and check constraint. Existing material quantities, request items and stock movements remain unchanged. Back up the database and verify the migration in an isolated MySQL schema before applying it to an existing deployment. The configured test account in this workspace currently fails authentication, so V6 has not been applied to the live database.

## V8 teacher temporary-password flag

V8 adds `users.must_change_password BOOLEAN NOT NULL DEFAULT FALSE`, preserving existing accounts. Admin-created and resent teacher credentials set it to true. A successful teacher password change clears it. No existing user rows are deleted or re-keyed.

## V9 teacher removal

V9 adds nullable `users.deleted_at`. Admin Delete sets this timestamp and deactivates the teacher. The row and its unique email remain to preserve request and movement history; the teacher list excludes removed accounts. This migration does not change existing rows.

## V10 archive physical movements

V10 adds `archive_documents` and append-only `archive_document_movements`. Existing request rows remain in `service_requests` with their original JSON answers. Physical IN creates a unique `AFD-{request ID}` document reference; OUT, RETURNED and DISPOSAL lock the document and enforce STORED → RETRIEVED → STORED or STORED → DISPOSED. One movement is allowed per approved request. The administrator explicitly records movement after approval. `storage_at` is UTC; the five-year retention date is derived from it. History is never deleted automatically. V10 applied successfully in an isolated MySQL 8.4 test schema; it was not applied to the existing application schema.
