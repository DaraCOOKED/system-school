# School of Business Material Request System

Team Carrot-6 · PSE Innovation Challenge 2026–27

The School of Business portal lets authorized teachers request materials from inventory and lets the administrator review requests, manage stock and manage teacher accounts. The code now includes the main screens and REST handlers. A live run against MySQL and SMTP delivery are still unverified. See [progress](docs/PROGRESS.md) for the current limits.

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
   ./mvnw spring-boot:run
   ```

4. In a second terminal, start Next.js.

   ```bash
   cd frontend
   npm install
   npm run dev
   ```

5. Open `http://localhost:3000`. Check `http://localhost:8080/api/health` and then `http://localhost:3000/api/health`. Both should return HTTP 200 with `{"status":"UP"}` when the backend and database are reachable.

The dev teacher emails are `teacher.one@example.test` and `teacher.two@example.test`. They share the development password set in `DEV_SEED_PASSWORD`. Start the backend with the `dev` profile before signing in. Changing seed variables does not rotate existing passwords. The admin signs in at `/admin/login` with the `ADMIN_EMAIL` and `ADMIN_INITIAL_PASSWORD` used when the admin account was first created. The administrator can create and reset teacher accounts from the Teachers page.

If sign-in says "Invalid credentials", first check that `/api/health` works through the frontend proxy, then inspect the account rows without displaying password hashes:

```sql
SELECT email, role, active, failed_login_attempts, locked_until FROM pse_material_request.users;
```

The admin bootstrap and dev seed do not replace an existing account's password. Five failed attempts lock an account for 15 minutes. Use the exact email already stored in the table. If it needs changing, use the application's account management for teachers. The single admin account currently has no reset screen.

The `prod` profile reads database and bootstrap credentials from the environment. The bootstrap runs only while the schema has no administrator. On first production startup, use the authorized administrator's account information. Use HTTPS and keep the Spring service behind the frontend proxy.

## Verify

In `backend/`, run `mvn verify`. For the MySQL startup test, set `RUN_MYSQL_TESTS=true` and export `TEST_DB_URL`, `TEST_DB_USERNAME` and `TEST_DB_PASSWORD` in the shell before running Maven. Provide a dedicated empty or previously migrated test schema. The test profile does not import the development `.env` or load dev fixtures. An initial test run creates `admin@example.test` in the test schema.

In `frontend/`, run `npm run test` and then `npm run build`. See [progress](docs/PROGRESS.md) for command results from this workspace.

## Email setup status

- Development and tests default to `MAIL_MODE=LOG`. Approval, delay and rejection write a notification row, then the after-commit listener logs the subject and body and marks the row sent. LOG mode sends no email.
- Production can use `MAIL_MODE=SMTP` with `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, and `MAIL_FROM_ADDRESS`. SMTP is blocked outside the prod profile to protect school staff during development. Failed delivery marks the notification FAILED without changing the request; the admin can retry it. Configure the real server and sender before production use.
- The startup guard blocks all SMTP delivery outside the `prod` profile and requires host, sender, username and password in production. Live SMTP delivery has not been tested with school accounts.
