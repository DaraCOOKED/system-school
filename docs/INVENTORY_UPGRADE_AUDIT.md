# Inventory, analytics and reporting upgrade audit

14 December 2026. This is a read-only assessment before changing the existing database.

## Reference catalog

- `/home/daracracker/Documents/STOCK REPORT_Material Request.pdf` is available locally. It is a five-page PDF whose table header reads **Item Name (Donation)** despite its filename. Text extraction yields 132 distinct item names: Hygiene 35, Office 78, Study 19. All rows use budget code `PP-PI-SOB`.
- The requested `STOCK REPORT_Material Request(1).pdf` is absent from the project, Documents, Downloads and connected Drive search. Do not import the catalog until both sources can be compared. The available PDF contains no stock balances, prices, donor names or images.
- Its units include `litter` and `Unit`; the proposed canonical spellings are `liter` and `unit`, pending comparison with the second PDF. Names, size variants, colors and packaging must remain distinct.

## Existing system

- `materials.stock_quantity`, `material_request_items.quantity` and `stock_movements.quantity_*` are integer based. Request DTOs and frontend quantity controls also require whole numbers. Fractional kilogram/liter support therefore requires a coordinated migration and API change, not a frontend-only edit.
- `stock_movements` stores total before/after balances but no Costing/Donation source. Approval deducts once per request item in a transaction and publishes an after-commit notification event. The email payload uses snapshotted material names and units; requester APIs expose only material ID, name and unit.
- The active database has three legacy materials: `A4 copy paper` (11 ream), `Binding folder` (14 piece), and `Whiteboard marker` (21 piece). None is an exact catalog-name match. Their source is unknown and must stay UNCLASSIFIED until reconciled by an administrator. No stock balance has been changed.
- The admin inventory page supports a basic name search and unclassified total adjustments. The teacher picker is a long select list. The stock history endpoint is paginated but has no source or date filters. There is no report/export library or page yet. `spring-boot-starter-mail` and the current notification path are present and must remain intact.

## Safe migration direction

1. Back up the existing database before applying new Flyway migrations outside an isolated test schema.
2. Add material metadata and a single shared catalog; import only after comparing both PDFs and existing names. Never initialize invented stock.
3. Preserve legacy quantities as UNCLASSIFIED source balances. Add source-specific ledger records and allocations, with a reconciliation transaction for moving verified balances to Costing or Donation.
4. Migrate all quantity columns and Java DTOs together to fixed-scale decimal arithmetic; retain whole-number validation for discrete units.
5. Calculate current source/total balances and period opening/closing balances from one consistent transaction and movement model. Exports must use the same reporting queries as analytics.
6. Keep requests, decisions, movements, users and notifications intact. Test Flyway and concurrent decisions in an isolated MySQL schema before considering the live database.

## Baseline verification

- Backend `./mvnw verify`: passed. Frontend `npm run test`: 4 passed. Frontend `npm run build` failed inside the sandbox because its TypeScript subprocess output was restricted; the outside-sandbox build passed with all 13 routes.
- The `feat/material-request` branch was selected. The working tree was clean at the start of this audit. No commit or database mutation was made.
