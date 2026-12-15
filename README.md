# PhysioConnect

PhysioConnect is a physiotherapy appointment booking platform with patient, doctor, and administrator workspaces.

## Technology

- Backend: Java 25, Spring Boot 3.5, Spring Security, Spring Data JPA, Flyway, MySQL
- Frontend: React 18, Vite, Tailwind CSS
- Payments: Razorpay Checkout and server-side payment verification

## Repository layout

```text
physioconnect 2/
  src/                 Spring Boot backend
  frontend/            React + Vite frontend
```

## Prerequisites

- JDK 25
- Maven 3.9+
- Node.js 22 and npm
- MySQL 8.x

## Backend setup

1. Create a MySQL database named `Physiology` (or set a different database in `DB_URL`).
2. Open a terminal in `physioconnect 2/`.
3. Configure environment variables before starting the backend:

| Variable | Purpose | Local example |
|---|---|---|
| `DB_URL` | JDBC connection URL | `jdbc:mysql://localhost:3306/Physiology?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `DB_USERNAME` | Database username | `root` |
| `DB_PASSWORD` | Database password | Your local MySQL password |
| `JWT_SECRET` | Signing secret for JWT tokens | A securely generated random secret of at least 256 bits |
| `COOKIE_SECURE` | Adds the Secure attribute to the refresh-token cookie | `false` for local HTTP; **`true` in HTTPS production** |
| `APP_BASE_URL` | Base URL used in email verification links | `http://localhost:8080` |
| `RAZORPAY_KEY_ID` | Razorpay key ID | Test key from Razorpay Dashboard |
| `RAZORPAY_KEY_SECRET` | Razorpay secret | Test secret from Razorpay Dashboard |
| `MAIL_HOST` | SMTP host (optional for local development) | Your SMTP host |
| `MAIL_PORT` | SMTP port | `587` |
| `MAIL_USERNAME` / `MAIL_PASSWORD` | SMTP credentials | Your SMTP credentials |

The application runs Flyway migrations automatically. Hibernate uses schema validation; it does not create or update tables.

Start the backend:

```bash
mvn spring-boot:run
```

The API is served at `http://localhost:8080`.

## Frontend setup

Open a second terminal:

```bash
cd "physioconnect 2/frontend"
npm ci
npm run dev
```

Vite prints the local frontend URL when the development server starts. Configure the frontend API base URL using the project's Vite environment configuration when running outside the default local setup.

Create a production build:

```bash
npm ci
npm run build
npm run preview
```

## Tests

Run backend tests from `physioconnect 2/`:

```bash
mvn test
```

Run the frontend production build from `physioconnect 2/frontend/`:

```bash
npm ci
npm run build
```

GitHub Actions runs backend tests against MySQL and builds the frontend on pushes and pull requests.

## Main capabilities

### Patients
- Register, sign in, and verify email.
- Browse physiotherapy services, locations, and doctors.
- Filter doctors and view profiles and reviews.
- Book appointments and pay through Razorpay or at the clinic.
- View, cancel, and reschedule eligible appointments.
- Continue payment for appointments awaiting payment.
- Review completed appointments.

### Doctors
- View assigned appointments and patient visit context.
- Manage weekly availability, breaks, and holidays.
- Mark eligible appointments completed or no-show.

### Administrators
- Manage doctors, services, and locations.
- Review and filter appointments and payment records.
- Settle pay-at-clinic payments after completed visits.
- Initiate and refresh eligible Razorpay refunds.

## Production checklist

Before deployment:

- Use a managed MySQL database and a dedicated database user with least-privilege access.
- Set all secrets through the hosting provider's secret manager; never commit real credentials.
- Configure HTTPS, allowed frontend origins, SMTP, and the production application base URL.
- Configure Razorpay production keys only after sandbox testing.
- Verify Razorpay webhooks and payment/refund reconciliation in the Razorpay dashboard.
- Back up the database and test Flyway migrations on a staging copy.
- Run patient, doctor, and administrator journeys on desktop and mobile.
- Review access control and privacy handling for patient medical-history notes.

**Payment note:** Automated CI verifies the backend test suite and frontend production build. It does not replace live Razorpay sandbox transactions or manual end-to-end browser testing.
