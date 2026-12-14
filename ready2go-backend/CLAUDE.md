# Ready2Go: bus ticket booking for Macedonia (graduation project, solo, FINKI)

## Stack
Spring Boot 4.1.0, Java 23 JDK (pom `java.version` = 21), Hibernate 7, Jackson 3, Spring Security 7, Lombok, Jakarta Validation,
Spring Mail + Thymeleaf (email templates only), ZXing (QR codes).
PostgreSQL 18 on port 5433 (database `ready2go`), app on port 8081. React + Vite (JavaScript) frontend comes later.
Package root: `com.example.ready2gobackend`. David writes mixed English / transliterated Macedonian.

## Build and run
`JAVA_HOME` is not set on this machine and `java` on PATH is a Java 8 JRE, so `mvnw` fails with "No compiler is provided".
Use: `$env:JAVA_HOME="C:\Users\DadidS\.jdks\openjdk-23.0.1"; .\mvnw compile` (or `spring-boot:run`).
`spring-boot:run` forks a separate JVM: stopping the Maven process can leave the app running on 8081.
DB password comes from the `DB_PASSWORD` environment variable (`spring.datasource.password=${DB_PASSWORD}`), set for the
Windows user with `setx`. Never put the real password in `application.properties`. Without the variable, startup fails with
"Could not resolve placeholder 'DB_PASSWORD'"; IntelliJ and terminals opened before `setx` need a restart to see it.
Email: `MAIL_ENABLED` defaults to false (emails are rendered and logged, not sent). To really send, set `MAIL_ENABLED=true`
plus `MAIL_HOST`/`MAIL_PORT` (default localhost:1025, e.g. Mailpit) or Gmail (`MAIL_HOST=smtp.gmail.com`, `MAIL_PORT=587`,
`MAIL_USERNAME`, `MAIL_PASSWORD` = app password, `MAIL_SMTP_AUTH=true`, `MAIL_STARTTLS=true`). Optional `MAIL_FROM`.

## Layout
`model`, `model/enumerations`, `repository`, `dto`, `service` (interfaces), `service/impl`, `controller`,
`exception`, `config`, `security`, `scheduler`, `payment`, `event`.
Rules: interfaces in `service/`, implementations in `service/impl`; services before controllers.
Schema is manual SQL in `db/migration/V1__init_schema.sql`, `ddl-auto=validate`. The file is a `pg_dump --schema-only` export
with the psql-only `\restrict` lines removed. After any schema change, update the database and this file together.
Dev seed: `src/main/java/com/example/ready2gobackend/db/dev/seed_dev.sql`
(inside the Java source tree, so it is not on the classpath; run it by hand on empty tables).
Email templates: `src/main/resources/templates/email/` (shared header/footer in `fragments.html`).
Uploaded files: `FileStorageService` / `LocalFileStorageService`, on disk under `app.storage.dir` (`STORAGE_DIR`, default
`./uploads` relative to the working directory, git-ignored), keys like `student-documents/2026/12/<uuid>.pdf`.

## Product rules
- Register: email, password, age, gender, "I'm a student". Roles: USER, DRIVER, ADMIN.
- Student uploads a university document (multipart part `file`: PDF, JPEG or PNG, max 5 MB; type detected from the file's
  first bytes, not the client's Content-Type). Only the owner or an admin can download it. Admin approves/rejects. Approved = 30% off, applied in the final step before payment.
  Valid until 31 October, counted from the UPLOAD date: uploaded October-December -> 31 Oct next year,
  January-September -> 31 Oct this year. Re-upload allowed from 1 October of the year the status ends (no gap while
  the admin reviews). Active only if `student && studentValidUntil >= today`.
- Routes are unique from/to pairs; a route has many trips from one or more companies. A trip has company, departure/arrival,
  price, return price, total/available seats.
- Search origin/destination, date/time, one-way or return. Results: departure, travel time, company, available seats.
- Card payment only in v1 (cash at stations = v2). Ticket + QR emailed and saved in profile; receipt emailed; failed payment shown on screen and emailed.
- Notifications (email): payment success (ticket + QR + receipt), payment failure, trip cancelled (refund or reopened return),
  student document approved/rejected. Each has an event in `event/`; `event/NotificationEventListener` handles all four
  (`@Async` + `@TransactionalEventListener(AFTER_COMMIT)`, errors logged, never affect the booking) and calls
  `NotificationService`, which reads the data in a short read-only transaction, then renders and sends with none open.
  The QR (inline PNG, `cid:ticket-qr`) encodes the ticket's `qrToken`; a return ticket uses the same QR for both legs.
- One ticket per user per trip (outbound and return legs alike): checked in `SeatReservationServiceImpl`
  and enforced by the partial unique index `uq_user_active_trip`.
- Return tickets are "open": paid upfront, user picks the return slot later in "My tickets". Reverse route, same company.
  Own return price set per trip by the company (not 2x one-way), fixed at purchase; student discount applies.
- Ticket statuses: OPEN, BOOKED, USED, EXPIRED, REFUNDED.
- Tickets can't be bought more than 30 days before departure (also applies to picking the return slot).
  A return ticket stays OPEN until 30 days after the outbound DEPARTURE (not the purchase), then becomes EXPIRED.
- No seat selection: lowest free seat auto-assigned. Seat held 5 minutes at checkout, then released.
- No user cancellation in v1. Company-cancelled trip = full refund. A return leg cancelled after the outbound was used reopens the ticket (OPEN, fresh 30 days).
- Immutable transaction history (price and trip snapshots).
- Driver scans QR (random token, not DB id); boarding window = 2h before departure until arrival.

## Technical decisions
- Concurrency: `@Version` on Trip + PESSIMISTIC_WRITE (`findByIdForUpdate`); partial unique indexes on active seats
  (`uq_active_seat`: trip + seat, `uq_user_active_trip`: trip + user).
- No DB transaction held during the card call (TransactionTemplate in purchase and cancellation). Events published in transactions; email listener must use `@TransactionalEventListener(AFTER_COMMIT)`.
- `PaymentGateway` interface; `MockPaymentGateway` accepts tokens `tok_visa`, `tok_mastercard`; fails on `tok_declined`, `tok_insufficient_funds`, `tok_expired`. Backend never sees raw card numbers. Stripe test mode later.
- Schedulers: release expired holds every minute; expire open return tickets hourly.
- TEMPORARY auth: `SecurityConfig` permits all (CSRF off); `@CurrentUserId Long` comes from the `X-User-Id` header
  (`security/CurrentUserIdResolver`, registered in `config/WebConfig`); `security/AccessGuard` does the role checks
  (`requireAdmin`, `requireDriverOrAdmin`). Replace all three with JWT + Spring Security role rules.
- Errors: `GlobalExceptionHandler` returns `ApiError` JSON.

## Status
Checked 2026-12-14.
Done: entities, repositories, DTOs, services, trip cancellation/refunds, exception handler, payment gateway, events, schedulers,
temporary auth, controllers, dev seed, schema SQL file, email notifications.
Postman: requests live in the Postman app only; there is no guide or collection in the repo (`postman/`, `.postman/` at the
repo root are local Postman files and git-ignored).
Endpoints (all under `/api`): `auth/register`, `routes` (+ `cities/from`, `cities/to`), `companies`, `trips` (+ `search`,
`{id}/cancel`, `{id}/retry-refunds`), `reservations`, `tickets` (+ `quote`, `purchase`, `{id}/payment`, `{id}/return-options`,
`{id}/return`), `payments`, `student-documents` (+ `me`, `me/latest`, `pending`, `{id}/file`, `{id}/approve`, `{id}/reject`),
`driver/scan`, `users` (+ `me`).
Verified: clean compile passes. The app starts with the controllers (schema validation passes, Tomcat on 8081).
Read-only smoke test on 2026-12-07 passed: routes list, trip search, `X-User-Id` errors (400 missing / 404 unknown user)
as `ApiError` JSON, `GET .../approve` gives 405. The schema file loads cleanly into an empty database
(8 tables, 18 indexes, same as `ready2go`; 19 with `uq_user_active_trip`, added 2026-12-08).
Tested 2026-12-08 against a throwaway copy of the DB: register, hold, purchase (one-way + return), one-ticket-per-trip
(service 400 + DB index), return expiry = departure + 30 days, return options and selection, student approve
(upload Dec 2026 -> 2027-10-31, Jan 2026 -> 2026-10-31), re-upload blocked until 1 Oct, 30% quote, reject.
Tested 2026-12-13 against a throwaway DB with a local SMTP sink: all four emails (approve, reject, declined card, purchase
one-way + return with student discount, return reopened, outbound refund); both QR codes decode to the ticket's `qrToken`.
Tested 2026-12-14 against a throwaway DB: student document upload (PDF, PNG; fake PDF -> 400, 6 MB -> 413, JSON -> 415,
missing part -> 400, second pending -> 400, path-like file name cleaned), download (owner 200 with same bytes, other user
403, admin 200, unknown 404), approve after upload. Deleting the stored file when the transaction rolls back is untested.
Email for a charge reversed after ticket creation failed (`payment-failed` with `reversed=true`) is untested.
Still untested: driver scan, `retry-refunds`, the other failure tokens (`tok_insufficient_funds`, `tok_expired`),
October renewal, hold expiry.
Known issues:
- The seed is not re-runnable: there is no unique constraint on company names, so a second run duplicates the companies,
  then stops at the `bus_route` unique constraint. Clear the tables first, preferably with `TRUNCATE ... RESTART IDENTITY`
  so ids stay predictable for Postman.
- The `Bitola -> Skopje` route has no trips, so a `Skopje -> Bitola` return ticket has no return options.

## Next
1. JWT login + role-based Spring Security (remove `X-User-Id`).
2. React frontend + CORS.
3. Optional: Stripe test mode, Flyway, S3-style storage behind `FileStorageService`.
(The earlier cleanups are already done: there is no `hibernate.dialect` property, and `open-in-view` is set to `false`.)
