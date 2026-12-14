# Inventory upgrade status — 14 December 2026

This audit distinguishes source code from the deployed database. The working tree is on `feat/material-request` and contains uncommitted work from the earlier upgrade. A read-only query found **3 materials** and Flyway **V5** as the latest applied migration. V6 exists only in the working tree. No application is listening on ports 8080 or 3000 in this workspace.

| Requirement | Status | Evidence and remaining work |
| --- | --- | --- |
| 132-material catalog | Not implemented | One PDF is available; the second is missing. No catalog seed/import exists; live table has 3 materials. |
| Hygiene, Office, Study | Partial | V6 adds category; material APIs and forms support it, but V6 is unapplied and catalog rows are absent. |
| Costing/Donation balances | Not implemented | Existing `materials.stock_quantity` and movement rows have no source field or balance table. |
| Image upload/replace/remove | Partial | Backend image API and admin UI exist in this working tree; V6 is unapplied, so these have not run against MySQL. |
| Visual teacher selection | Partial | New searchable, paginated picker and teacher-safe DTO build; runtime integration remains unverified. |
| Source-based restocking | Not implemented | Existing stock adjustment endpoint records only total quantity. |
| Approval allocation | Not implemented | Approval still deducts from one total balance. Existing transaction and email paths were preserved. |
| Filtered Stock History | Partial | Existing page and API paginate and filter by material only; source, category, type, date and export are absent. |
| Reports & Analytics | Partial | `/admin/reports` now has six Recharts views, period/category/material filters, previous-period comparisons and rule-based insights from database queries. Source breakdown remains absent; authenticated visual verification is pending. |
| Excel export | Partial | Real combined `.xlsx` download from the filtered report data, with Summary, Requests, Material Demand, Stock Activity, Consumption and Materials to Review sheets. Source-specific and historical opening/closing stock workbooks remain absent. |
| PDF export | Partial | Real printable combined PDF from the same filtered report data with the PSE logo, summary, tables and signature line. Source breakdown, charts and page-number polish remain absent. |
| Updated sidebar | Implemented in working tree | Reports & Analytics link now appears under Material Overview; production build includes `/admin/reports`. Running deployment is not updated. |

The checkout has no OTP or PSE email-authentication code, even though the stakeholder says those features are running. Locate the deployment branch before applying this working tree to that application. Do not overwrite that authentication implementation.

## Verification and blockers

- Backend `./mvnw verify`: passed, 40 tests, 3 MySQL tests skipped.
- Frontend `npm run test`: 4 passed. `npm run build`: passed; route list includes `/admin/reports`.
- Live database was queried read-only. No migrations or catalog import were applied and no emails were sent.
- The configured `material_test` account is rejected by MySQL, so V6 and new APIs have not been integration-tested. Back up the live schema and verify migrations in an isolated schema before starting this backend against it.
- The second official PDF is required before the 132-item import can be checked for exact names and units. The available file's table header says Donation despite its filename.

## Dashboard redesign verification

- Added Recharts 3.11.3 and React-matched `react-is` 19.3.1. Added Apache POI 5.4.1 and OpenPDF 2.4.1 for real file generation. The report endpoint now returns filtered daily activity, consumption, category demand, prior-period comparisons and materials requiring attention. Cross-material charts count transactions/requests; only a selected material's consumption is shown as a quantity in its own unit.
- `./mvnw verify`, `npm run test` and `npm run build` pass. The export test opens the generated XLSX and PDF and checks formula-like text escaping. Read-only MySQL execution validated chart SQL syntax and found real activity/consumption rows. The running backend on 8080 predates these changes, so it does not expose the new endpoint until restart.
- One admin login attempt using the ignored bootstrap password returned 401, indicating the existing admin password differs. No further attempts were made. Therefore authenticated report API responses, actual downloads and an authenticated visual screenshot remain unverified. Port 8080/3000 processes were left untouched; the temporary backend on 8081 was stopped.
- Costing/Donation source tracking, full source exports, all 132 categories, and historical opening/closing balances still require separate inventory migration and verified source data. No source figures are fabricated.
