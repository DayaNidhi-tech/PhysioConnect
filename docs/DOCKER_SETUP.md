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

## Database backup and restore

The repository includes backup and restore helpers:

```sh
DB_PASSWORD='your-database-password' ./scripts/backup-mysql.sh
DB_PASSWORD='your-database-password' ./scripts/restore-mysql.sh ./backups/physioconnect-YYYYMMDDTHHMMSSZ.sql.gz
```

The backup script creates a compressed MySQL dump and removes backups older than 30 days by default. Set `BACKUP_DIR` or `RETENTION_DAYS` to customize it. Store backups outside the application host as well; a local backup alone does not protect against host loss.

Example daily cron entry (adjust the repository path and use a protected environment file rather than placing passwords directly in the crontab):

```cron
0 2 * * * cd /opt/physioconnect && set -a && . /etc/physioconnect/backup.env && set +a && ./scripts/backup-mysql.sh
```
