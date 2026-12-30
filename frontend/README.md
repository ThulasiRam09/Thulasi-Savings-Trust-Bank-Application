# Nexora Bank frontend

The frontend is a JavaScript-only React application built with Vite. It uses
the Spring Boot API when available and switches to clearly labeled sample data
when the API cannot be reached. Beneficiaries, cards, and preferences are local
preview features because the current backend does not provide endpoints for
them.

## Run locally

1. Start the Spring Boot backend from the repository root:

   ```powershell
   .\run-backend.cmd
   ```

   On Windows, use this script instead of `mvn spring-boot:run`; it packages
   the application and runs the executable JAR, avoiding classpath issues when
   the project folder path contains non-ASCII characters.

2. In a second terminal, start the frontend:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

3. Open the Vite URL printed in the terminal (normally
   `http://localhost:5173`). Requests to `/api` are proxied to
   `http://localhost:8080`.

The frontend can also run without the backend in sample-preview mode.

## Verify

```powershell
npm run lint
npm run build
npm run test:e2e
```

The browser tests use the current local app and avoid completing money
transfers or changing backend data. Install the Playwright browser once with
`npx playwright install chromium`.
