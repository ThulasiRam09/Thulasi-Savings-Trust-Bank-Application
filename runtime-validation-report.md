# Runtime Validation Report

**Generated**: 2026-11-13T20:10:21+05:30  
**Target**: `C:\Users\naina\OneDrive\ドキュメント\infosys\BankManagementSystem-SpringBoot\BankManagementSystem`

## Summary

| Step | Status | Exit Code | Details |
|---|---|---:|---|
| Startup | PASS | 0 | H2-backed Spring Boot API and Vite frontend started; Playwright waited for `/actuator/health` and the frontend URL. |
| Backend integration tests | PASS | 0 | `mvn clean test`; 9 tests, 0 failures, 0 errors, 0 skipped. |
| Frontend lint | PASS | 0 | `npm run lint`; no diagnostics. |
| Frontend production build | PASS | 0 | `npm run build`; React assets generated. |
| Browser end-to-end | PASS | 0 | `npx playwright test`; 4 tests passed. |
| Production database / deployment | UNVERIFIED | n/a | No production MySQL connection, Render service, or public URL was supplied. Docker was unavailable, so the container image was not built here. |

**Overall**: NEEDS_SIGNOFF

The local API, frontend, and key user journeys pass using an isolated H2
database. This does not verify production MySQL compatibility, existing-data
migration, Render networking, or a public deployment.

## Legacy Test Migration

| Decision | Source | Details |
|---|---|---|
| rewrite | Discovered Playwright tests | Earlier tests targeted the previous preview UI and were adapted to exercise the API-backed customer and administrator journeys. |

| Previous test file | Current coverage | Journey |
|---|---|---|
| `dashboard.spec.js` | `dashboard.spec.js` | Register, approve, open funded account, sign in, verify database-backed balance, session persistence, and logout protection. |
| `settings-and-auth.spec.js` | `settings-and-auth.spec.js` | Validate registration, reject duplicate email, and deny login/protected access to pending users. |
| `transfer.spec.js` | `transfer.spec.js` | Open two accounts, transfer funds, and verify transaction history and updated balance. |
| N/A | `admin-security.spec.js` | Search and activate a customer as admin; verify customer requests to admin APIs are forbidden. |

## Test Evidence

- Backend: `mvn clean test` — 9 tests passed.
- Browser: `npx playwright test` from `frontend/` — 4 tests passed.
- Frontend: `npm run lint` and `npm run build` from `frontend/` — both passed.
- Browser runtime: Node.js `v24.14.1`, Playwright `1.65.0`; Chromium installation completed successfully.
- Infrastructure capability: Docker CLI was not found. The backend browser suite therefore uses H2 in MySQL compatibility mode. This is a reduced-fidelity substitute; it does not prove behavior against the existing MySQL database.
- The production build includes a lazily loaded particle-background chunk of approximately 872.5 KB minified (232.3 KB gzip). Device-level performance and pixel-level visual regression were not measured.

## Remaining Verification

1. Connect the app to the actual `novabank` MySQL instance using deployment-only
   credentials and confirm schema initialization preserves existing records.
2. Verify legacy accounts are manually reviewed and linked before customers
   gain access to them.
3. Build and run the Docker image, then configure the Render datasource,
   administrator secrets, and exact HTTPS `APP_CORS_ALLOWED_ORIGINS` value.
4. Run registration, administrator approval, login, ownership, and transfer
   checks against the production-like MySQL deployment before enabling public
   users.
