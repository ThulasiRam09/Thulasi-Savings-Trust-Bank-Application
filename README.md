# Thulasi Savings & Trust Bank

A full-stack **digital banking simulation platform** built with **React 19 + Vite** and **Spring Boot 3.3 + Spring Data JPA + MySQL 8**. Designed with a midnight-navy, deep-indigo, and electric-violet visual system (with saved light/dark theme preferences), role-separated Customer and Administrator workspaces, append-only decimal ledger accounting, and idempotent financial APIs.

> **Simulation Notice:** This platform simulates retail banking workflows for demonstration and portfolio purposes. Do not enter real bank credentials or sensitive financial information.

## Architecture

```text
React 19 UI (Vite) ──► Spring Security Session + CSRF ──► REST Controllers ──► Services ──► Spring Data JPA ──► MySQL 8
```

- **Backend (`src/main/java/com/bank`)**: Controllers, Services, Repositories, Entities, DTOs, Security (`BCrypt(12)`, session fixation protection, `CookieCsrfTokenRepository`, `CustomerStatusFilter`), and centralized `GlobalExceptionHandler`.
- **Frontend (`frontend/src`)**: Modular React SPA with custom geometric SVG icons, responsive collapsible sidebar, accessible forms/modals, interactive SVG charts, and dark/light CSS token system (`Inter` font + `tabular-nums`).
- **Database (`src/main/resources`)**: `schema.sql` for automatic table initialization and `db/manual/V3_nova_bank_upgrade.sql` for safe, non-destructive upgrades from legacy `DOUBLE` schemas to `DECIMAL(15,2)`.

## Key Features

### Authentication & Recovery
- Split-screen sign-in, customer registration, forgot-password, and reset-password flows.
- Password visibility toggle and 5-requirement strength meter (8–64 chars, uppercase, lowercase, digit, symbol, no spaces).
- Duplicate email **and** mobile number validation (`409 Conflict`).
- SHA-256 hashed, single-use, 30-minute expiring password reset tokens (SMTP email delivery when configured; development token fallback when `APP_EXPOSE_DEV_RESET_TOKEN=true`).
- Change password from Profile & Security settings.
- Sliding-window rate limiting on login, registration, password reset, recipient lookup, and transactions (`429 Too Many Requests`).

### Customer Workspace
- Personalized dashboard with animated total balance hero card, balance hide/show toggle, quick actions, masked-by-default account cards with reveal toggle, real ledger Income/Expense/Net summary cards, and interactive 6-month Cash Flow chart.
- Multiple accounts supporting **Savings**, **Current**, and **Salary** types with configurable minimum balances and daily withdrawal/transfer limits.
- Self-service or admin-approval account opening controlled by bank settings.
- Immediate simulated **Deposits** and **Withdrawals** with decimal (`BigDecimal`) arithmetic, minimum-balance and daily-limit enforcement, idempotency keys, notifications, and downloadable HTML / printable receipts.
- Guided **Internal Fund Transfers** (own accounts and cross-customer) with masked recipient lookup verification, atomic debit/credit, pessimistic row locking, and idempotency protection.
- Searchable, server-paginated **Transactions** with Table and Timeline views, formula-safe **CSV Statement Export**, and receipt viewer.
- Beneficiaries CRUD, in-app **Notifications** center with unread badge, private JPEG/PNG profile photos, and saved light/dark theme preference.

### Administrator Console
- **Overview**: Real DB-backed KPIs (customers, active/frozen/closed accounts, pending requests, deposits, withdrawals, transfer volume, daily transactions), 7/30/90-day multi-series activity chart, 3-segment volume donut chart, pending request queue, recent operational audit events.
- **Customer Management**: Search by name/email/mobile/ID/account number, edit details, activate/suspend access with recorded reason, open accounts, link legacy accounts.
- **Account Management**: Bank-wide account listing with filters, freeze/unfreeze, close zero-balance accounts, **per-account limit overrides**, and **append-only ledger adjustments** (`LEDGER ADJUSTMENT CR`/`DR`) with mandatory audit reasons.
- **Transactions**: Full paginated ledger search and audited CSV report export.
- **Bank Settings**: Configure bank display name, tagline, operational notice banner, enabled account types, minimum balances per type, single/daily transaction limits, and self-service opening policy.
- **Security Center & Audit Logs**: Monitor failed sign-ins, active users, security events, and searchable/filterable immutable audit trails with actor/target identities.

## Environment Configuration

Copy values from [`.env.example`](.env.example) into your shell or secret manager. **Never commit credentials.**

| Variable | Description | Default |
|---|---|---|
| `SPRING_DATASOURCE_URL` | JDBC MySQL URL | `jdbc:mysql://localhost:3306/novabank?...` |
| `SPRING_DATASOURCE_USERNAME` | MySQL username | `root` |
| `SPRING_DATASOURCE_PASSWORD` | MySQL password (required) | *(empty)* |
| `ADMIN_EMAIL` | Optional bootstrap admin email | *(empty — preserves existing admin)* |
| `ADMIN_PASSWORD` | Optional bootstrap admin password (12–64 chars) | *(empty)* |
| `APP_CORS_ALLOWED_ORIGINS` | Allowed frontend origins | `http://localhost:5173,http://127.0.0.1:5173` |
| `APP_RATE_LIMIT_ENABLED` | Enable in-memory rate limiting | `true` |
| `APP_EXPOSE_DEV_RESET_TOKEN` | Return reset token in response when SMTP is unset (`false` in `prod`) | `true` |
| `MAIL_HOST` / `MAIL_PORT` / `MAIL_USERNAME` / `MAIL_PASSWORD` | Optional SMTP settings | *(empty)* |
| `MAIL_HEALTH_ENABLED` | Include SMTP check in `/actuator/health` | `false` |

## Database Migration (Existing MySQL Database)

Before running the upgraded build against an existing `novabank` database, back up your database and run:

```powershell
mysql -u root -p novabank < src\main\resources\db\manual\V3_nova_bank_upgrade.sql
```

This non-destructive migration converts money columns to `DECIMAL(15,2)`, widens `transaction_id` to `VARCHAR(50)`, adds query indexes, creates `bank_settings`, `account_policy`, `password_reset_token`, and `customer_notification`, seeds default bank settings, and backfills `account_policy` rows for existing accounts.

## Local Development

Requirements: **Java 17+**, **Maven**, **Node.js 20.19+**, and **MySQL 8**.

```powershell
# 1. Start the Spring Boot backend (from BankManagementSystem/)
$env:SPRING_DATASOURCE_PASSWORD = "your-local-mysql-password"
mvn -f pom.xml -DskipTests package
java -jar "target\bank-management-system-1.0.0-SNAPSHOT.jar"
```

*(Note: Packaging and running the executable JAR avoids classpath issues on Windows paths containing Unicode characters.)*

```powershell
# 2. Start the React / Vite frontend (in a second terminal)
cd frontend
npm ci
npm run dev
```

Open `http://localhost:5173` (Vite proxies `/api` requests to `http://localhost:8080`). Backend health is available at `http://localhost:8080/actuator/health`.

## Testing & Verification

```powershell
# Backend integration tests (runs on isolated H2 MySQL-mode DB)
mvn clean test

# Frontend lint & production build
cd frontend
npm run lint
npm run build

# End-to-end browser suite (Playwright + isolated H2 backend)
npm run test:e2e
```
