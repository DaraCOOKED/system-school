# Architecture

The browser serves the Next.js App Router UI and calls same-origin `/api/...`. The Next.js rewrite forwards that prefix to Spring Boot through the server-only `BACKEND_URL`, read at build time. Next.js has no API routes, server actions, database access or SMTP credentials. Local ports are 3000 for Next.js, 8080 for Spring Boot, and 3306 for MySQL.

Spring Boot owns authentication, authorization, inventory, requests and notifications. Group backend code by feature, with record DTOs at the boundary, services for transactions and business rules, and repositories for database access. Use JPA for application persistence and Flyway for schema changes. The two startup runners use parameterized Spring JDBC for bootstrap data.

The backend permits health and sign-in calls publicly. Its session authentication and route rules protect every admin endpoint. CSRF tokens are issued by `GET /api/auth/csrf` and sent by the frontend HTTP wrapper on mutations. The current frontend uses that wrapper directly. TanStack Query is still unavailable from the restricted package registry.

The decision transaction locks the request and materials, writes the outcome, inventory movements and notification, then commits. The after-commit listener processes the exact decision notification after commit in a separate transaction. LOG mode sends nothing and retains Not sent status. Resend REST mode claims and commits Sending before network I/O, persists a stable payload/idempotency key and records provider acceptance independently. The API key is backend-only. Failed or interrupted notifications can be retried individually. See [email setup](EMAIL_SETUP.md).

The dev profile loads dev fixtures and supports local HTTP cookies. Production and test load the shared Flyway locations and use secure cookie defaults. The test profile targets its own MySQL schema.
