# Gmail SMTP notifications

The backend uses Spring Boot JavaMailSender with Gmail SMTP at `smtp.gmail.com:587`, authentication, and required STARTTLS. It reuses the existing approval, delay, and rejection templates, after-commit notification records, and admin retry control. Resend remains available with `EMAIL_MODE=RESEND`.

In the ignored repository-root `.env`, configure:

```dotenv
EMAIL_MODE=SMTP
MAIL_USERNAME=dara.somnang.dev@gmail.com
MAIL_PASSWORD=your-Google-App-Password
MAIL_FROM_NAME=SoB Administration
MAIL_FROM_ADDRESS=dara.somnang.dev@gmail.com
EMAIL_TEST_MODE=true
SMTP_TEST_EMAIL=approved-test-teacher@example.com
```

Replace `SMTP_TEST_EMAIL` with one designated test teacher's real address before starting the SMTP backend. Test mode sends only to that address and prefixes the subject with `[TEST]`; the requester's original email remains in MySQL. The backend refuses to start in test mode without a test recipient or App Password. Never put credentials in frontend variables or tracked files. With `EMAIL_TEST_MODE=false`, SMTP routes each notification to its saved requester email in any profile; use this only when those addresses are intended recipients.

Start from `backend/` with `env -u EMAIL_MODE -u EMAIL_TEST_MODE ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`. Stop any older process on port 8080 first. The dev profile imports `../.env`; changing it requires a restart. Exported email variables override the file, so the `env -u` prefix lets `.env` supply the mode and test flag. The admin request details page shows the active mode and recipient policy. A decision creates a notification, then the async after-commit listener sends it. Retry acts only on the notification. SMTP acceptance is not proof of inbox delivery. A failed or interrupted SMTP send can have uncertain acceptance, so check the test inbox before retrying. Old Resend notifications with frozen payloads may require reconciliation before sending through SMTP.

## Teacher credential delivery

Teacher account creation and **Resend credentials** send directly to the teacher address in the account. In production, only `@pse.ngo` addresses are accepted. In development or staging, set `TEACHER_TEST_EMAIL_ALLOWLIST` to a comma-separated list of exact test recipients (for example `test.teacher@example.test`); an empty list blocks teacher creation and resend. This is independent of `SMTP_TEST_EMAIL` and does not alter request notification routing. The backend sends credentials through the existing Gmail SMTP client when `EMAIL_MODE=SMTP` and reports success only after Gmail accepts the message. The teacher must change the temporary password on first login. Keep the Gmail App Password in backend environment settings, never in source or frontend code.
