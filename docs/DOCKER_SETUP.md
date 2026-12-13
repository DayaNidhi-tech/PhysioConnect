# PhysioConnect Docker Setup

## Requirements
- Docker Engine and Docker Compose v2
- A strong database password
- A long random JWT signing secret

## Configure environment variables

Set these variables in the shell where Docker Compose will run:

- `DB_PASSWORD` — MySQL root password
- `JWT_SECRET` — strong secret used to sign JWTs
- `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET` — optional for Razorpay test/live payments
- `RAZORPAY_WEBHOOK_SECRET` — optional until the Razorpay webhook is configured
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD` — optional SMTP configuration
- `APP_BASE_URL` — public frontend URL used in verification emails

Do not commit real values or an environment file to Git.

## Start the application

From the repository root:

```sh
docker compose up --build -d
```

Open the frontend at `http://localhost`. The frontend container proxies `/api/*` requests to the Spring Boot backend. MySQL data is stored in the named `physioconnect_mysql` volume.

## Stop the application

```sh
docker compose down
```

To remove the database volume as well (this permanently deletes local database data):

```sh
docker compose down -v
```

Flyway applies database migrations automatically when the backend starts.
