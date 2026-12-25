# School of Business Material Request System

Team Carrot-6 · PSE Innovation Challenge 2026–27

The School of Business portal lets authorized teachers request materials from inventory and lets the administrator review requests, manage stock and manage teacher accounts. Gmail SMTP sends decision notifications; Resend remains an optional provider. See [progress](docs/PROGRESS.md) for the current limits.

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
   env -u EMAIL_MODE -u EMAIL_TEST_MODE ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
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

## Email setup

See [Gmail SMTP setup](docs/SMTP_SETUP.md) for the current backend configuration, test recipient and retry steps. Gmail SMTP uses `EMAIL_MODE=SMTP`; [Resend setup](docs/EMAIL_SETUP.md) remains available as an optional provider. The root `.env` is imported only by the `dev` profile; Spring does not export its values into the terminal.

The imported `.env` uses Java properties syntax. Write `MAIL_FROM_NAME=SoB Administration` without surrounding quotes; quotes become part of the value and cause SMTP startup validation to fail. Exported shell variables take precedence over `.env`, so clear stale `EMAIL_MODE` and `EMAIL_TEST_MODE` overrides as shown in the backend start command above.

## Material images and upgrade safety

The administrator can upload, replace and remove JPG, PNG or WebP material images from Inventory Management. Images are stored outside the source tree in `MATERIAL_UPLOAD_DIR` (default: `../uploads/materials` when starting from `backend/`). The database stores only generated filenames. Keep the upload directory on persistent storage and back it up together with the MySQL database; restoring one without the other can leave missing or unreferenced images. The directory is excluded from Git. The backend limits files to 5 MB and validates decoded image content. Teachers see the image and description but no stock balance in the material catalog API.

The inventory upgrade is in progress. Before starting a backend against an existing database, back up that database and validate new Flyway migrations in a dedicated MySQL test schema. The current test-schema credentials in this workspace are rejected by MySQL, so the V6 migration has not yet been verified against MySQL or applied to the live schema. See [upgrade audit](docs/INVENTORY_UPGRADE_AUDIT.md) for the missing second catalog PDF and migration plan.

For admin-created teacher credentials in local or staging testing, set `TEACHER_TEST_EMAIL_ALLOWLIST` to exact teacher test addresses in the backend environment. Production accepts only `@pse.ngo` teacher addresses. Credential email is always sent to the stored teacher address and requires a password change at first sign-in.
