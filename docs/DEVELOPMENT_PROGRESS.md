# PhysioConnect Development Progress

## Current Checkpoint — 2026-12-13

The implementation is being developed on `feature/doctor-admin-workflows`, based on the clean `main` checkpoint `c4003e57b8463e19066c94af1b0ce0fabc7d0df9`.

### Backend
- Spring Boot 3.5.16, Spring Security, Spring Data JPA, MySQL and Flyway.
- JWT authentication, refresh-token rotation/revocation, patient registration and email verification.
- Patient profile read/update APIs.
- Doctor administration, activation, availability, breaks, holidays and slot generation.
- Doctor appointment list, patient directory, patient appointment history, monthly calendar, earnings and reviews.
- Patient booking, cancellation, rescheduling, appointment status changes and admin cancellation override.
- Appointment-context medical-history notes with role/ownership checks.
- Appointment status/activity history.
- Automatic expired-hold cleanup and 24-hour appointment reminders.
- Razorpay order creation, checkout signature verification, captured/failed webhook reconciliation and expired-hold auto-refund.
- Pay-at-Clinic booking and post-completion settlement.
- Payment history, admin transaction filters, PDF invoices and eligible Razorpay refunds.
- Patient reviews, doctor rating aggregation and admin review moderation.
- Admin user activation/deactivation, location lifecycle management and operational analytics.
- Admin CSV and PDF appointment/payment reports.
- Transactional emails dispatched asynchronously through a bounded Spring task executor.

### Database
- Flyway migrations through V10.
- V7: payment method and nullable Razorpay order ID.
- V8: Razorpay refund ID.
- V9: appointment reminder timestamp.
- V10: appointment status/activity history.

### Frontend
- React + Vite application with patient, doctor and admin role-protected workspaces.
- Patient booking, appointments, profile and payment history.
- Doctor schedule, appointments, patient history, calendar, earnings and reviews.
- Admin doctors, users, services, locations, appointments, payments, reviews, analytics and report exports.

### Deployment and verification
- Dockerfiles for Spring Boot and React/Nginx.
- Docker Compose stack for MySQL, backend and frontend.
- Environment-variable configuration for database, JWT, SMTP and Razorpay credentials.
- GitHub Actions validates backend compilation/tests against MySQL, frontend production build, Compose configuration and frontend container build.
- Latest verified CI run before the most recent appointment-override refinements: 5 tests passed, frontend build passed, and Docker deployment validation passed. Re-run CI after the latest changes before merging.

## Remaining production rollout tasks

1. Configure real SMTP and Razorpay Test Mode credentials in the deployment environment; configure the Razorpay webhook URL and secret in the Razorpay dashboard.
2. Perform manual end-to-end checks with real development data: registration/email verification, booking, Razorpay success/failure, webhook reconciliation, refunds, Pay-at-Clinic settlement, reminders and admin workflows.
3. Configure HTTPS/TLS at the production reverse proxy and establish scheduled database backups with retention.
4. Expand service-layer automated tests and run performance/security checks before production launch.

## Security

- Never commit `.env`, database passwords, JWT secrets, SMTP credentials, Razorpay keys or webhook secrets.
- Configure `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`, and optional `MAIL_*` values through the deployment environment.
