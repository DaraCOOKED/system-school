# Architecture

The browser serves the Next.js App Router UI and calls same-origin `/api/...`. The Next.js rewrite forwards that prefix to Spring Boot through the server-only `BACKEND_URL`, read at build time. Next.js has no API routes, server actions, database access or SMTP credentials. Local ports are 3000 for Next.js, 8080 for Spring Boot, and 3306 for MySQL.

Spring Boot owns authentication, authorization, inventory, requests and notifications. Group backend code by feature, with record DTOs at the boundary, services for transactions and business rules, and repositories for database access. Use JPA for application persistence and Flyway for schema changes. The two startup runners use parameterized Spring JDBC for bootstrap data.

The backend currently permits `GET /api/health` and denies every other route. The session, CSRF and role flows will be wired in Phase 5. The frontend will use TanStack Query hooks and a single HTTP wrapper for API calls, CSRF headers and typed problem responses.

A future decision transaction will lock the request and materials, write the outcome, inventory movements and notification, then commit. The after-commit listener will send the notification through the configured log or SMTP mode and store its own result.

The dev profile loads dev fixtures and supports local HTTP cookies. Production and test load the shared Flyway locations and use secure cookie defaults. The test profile targets its own MySQL schema.
