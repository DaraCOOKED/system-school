# Frontend

See the [project README](../README.md) for setup, environment variables and verification.

## Interface routes

- `/`: Request Services homepage; `/login`: requester sign-in; `/requests/material`: request form and its `/success` confirmation.
- `/admin/login`: administrator sign-in; `/admin`: general service dashboard; `/admin/material-overview`: material overview dashboard.
- `/admin/requests` and `/admin/requests/[id]`: request list and decisions; `/admin/inventory`: materials and stock changes; `/admin/stock-history`: database movement history; `/admin/teachers`: requester account administration.

The four PSE colors and shared page, form, table and status styles live in `app/globals.css` and `components/common/ui.tsx`. The admin sidebar is responsive and the Material Overview group expands. All data calls go through the same-origin `/api` rewrite. The image in `references/ui-board.png` is a design reference only.

Teacher accounts are created from `/admin/teachers` using a backend-generated temporary password and direct email delivery. Authenticated teachers can view their details and update their password at `/account`.
