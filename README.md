# School of Business Material Request System

Team Carrot-6 · PSE Innovation Challenge 2026–27

The School of Business portal will let authorized teachers request materials from live inventory and let the administrator decide requests and manage stock. The current implementation contains the backend foundation and a public portal shell. The homepage shows four services and the Material Request page shows the requester and materials sections. Sign-in, submitting requests, inventory, decisions, notifications and the original form questions are still pending. See [progress](docs/PROGRESS.md) for verification status and open items.

## Prerequisites

- Java 21 and Maven 3.9 or later. Check `mvn -v` to confirm Maven is using Java 21.
- Node.js 22.12+ on the 22.x line, 24.x, or 26+. The configured Vitest version sets the minimum. Use npm.
- MySQL 8.x, at least 8.0.16, with both development and test schemas. Use a database administrator account to create the schemas and accounts. The application runs with its own account.
- Access to Maven Central and the npm registry for the initial dependency install.

## Set up MySQL

Create two schemas and schema-scoped users. Substitute separate development and test passwords before running the SQL as a database administrator.

```sql
CREATE DATABASE pse_material_request CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE DATABASE pse_material_request_test CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'material_app'@'localhost' IDENTIFIED BY 'replace-with-development-password';
CREATE USER 'material_test'@'localhost' IDENTIFIED BY 'replace-with-test-password';

GRANT SELECT, INSERT, UPDATE, CREATE, ALTER, INDEX, REFERENCES
  ON pse_material_request.* TO 'material_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, CREATE, ALTER, INDEX, REFERENCES
  ON pse_material_request_test.* TO 'material_test'@'localhost';
```

Development accounts assume the database and backend run on the same machine. Adapt the MySQL account host for your topology. Flyway applies the schema and development fixture migration when the dev backend starts.

## Configure and run

1. From the repository root, copy `.env.example` to `.env`. Set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and all three `ADMIN_*` variables. Use an `@example.test` address for the local admin. To create the demo teachers, also set `DEV_SEED_PASSWORD`.
2. Copy `frontend/.env.local.example` to `frontend/.env.local`. Keep only the backend origin in `BACKEND_URL`. Set it before running a production frontend build.
3. Start Spring Boot from `backend/`.

   ```bash
   cd backend
   mvn -Dspring-boot.run.profiles=dev spring-boot:run
   ```

4. In a second terminal, start Next.js.

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

5. Open `http://localhost:3000`. Check `http://localhost:8080/api/health` and then `http://localhost:3000/api/health`. Both should return HTTP 200 with `{"status":"UP"}` when the backend and database are reachable.

The dev teacher emails are `teacher.one@example.test` and `teacher.two@example.test`. They share the development password set in `DEV_SEED_PASSWORD`. Changing seed variables does not rotate existing passwords. Sign-in is planned for Phase 5.

The `prod` profile reads database and bootstrap credentials from the environment. The bootstrap runs only while the schema has no administrator. On first production startup, use the authorized administrator's account information. Use HTTPS and keep the Spring service behind the frontend proxy.

## Verify

In `backend/`, run `mvn verify`. For the MySQL startup test, set `RUN_MYSQL_TESTS=true` and export `TEST_DB_URL`, `TEST_DB_USERNAME` and `TEST_DB_PASSWORD` in the shell before running Maven. Provide a dedicated empty or previously migrated test schema. The test profile does not import the development `.env` or load dev fixtures. An initial test run creates `admin@example.test` in the test schema.

In `frontend/`, run `npm run test` and then `npm run build`. See [progress](docs/PROGRESS.md) for command results from this workspace.

## Email setup planned for Phase 9

- Development and tests default to `MAIL_MODE=LOG`. Keep sending in log mode for normal development.
- To inspect mail in Mailtrap Email Sandbox, set `MAIL_MODE=SMTP`, `MAIL_HOST=sandbox.smtp.mailtrap.io`, `MAIL_PORT=2525`, `MAIL_STARTTLS=true`, `MAIL_SSL=false` and enter the sandbox credentials. The sandbox captures mail.
- After explicit approval for real sending, production uses `MAIL_MODE=SMTP`, `MAIL_HOST=smtp.resend.com`, `MAIL_USERNAME=resend` and a Resend API key in `MAIL_PASSWORD`. Use port 587 with STARTTLS or 465 with SSL. Set `MAIL_FROM_ADDRESS` to a verified sender domain and optionally set `MAIL_REPLY_TO`.
