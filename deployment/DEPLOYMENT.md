# Initial free deployment (Render + Neon)

This is a portfolio/demo deployment guide, not a production hosting recommendation. The Render web service serves both the built React application and Spring Boot API from **one origin**. This is intentional: the frontend continues to call relative `/api/...` URLs and the existing HttpOnly refresh cookie remains `Secure` and `SameSite=Strict`. No permissive CORS policy or cross-site cookie is needed.

## Architecture

```text
Browser
  | HTTPS (one Render origin)
  v
Render Web Service (Docker, free tier)
  |-- React/Vite build served as Spring Boot static resources
  |-- Spring Boot REST API (/api/**)
  |-- Health endpoint (/actuator/health)
  |
  | TLS PostgreSQL connection
  v
Neon PostgreSQL (Free plan)
```

## Before you start

- Push the reviewed deployment changes to the GitHub `main` branch.
- Create a free account at [Neon](https://neon.com/) and [Render](https://render.com/).
- Use synthetic demo data only. Do not enter real citizen records, Aadhaar numbers, or other sensitive personal information.
- Do not commit database credentials or the JWT secret.

## 1. Create the Neon database

1. In Neon, create a project and database for this demo.
2. Open the project's **Connect** dialog and copy the connection details. Choose the standard/direct connection string if available; pooled connections are also supported by the PostgreSQL JDBC driver.
3. Convert the PostgreSQL URL to JDBC form if Neon gives you a URI. For example:

   ```text
   postgresql://USER:PASSWORD@HOST/DBNAME?sslmode=require
   ```

   becomes:

   ```text
   jdbc:postgresql://HOST/DBNAME?sslmode=require
   ```

4. Keep the username and password separately for the Render environment variables. Do not paste credentials into GitHub, this document, or chat.

On first application startup, Flyway applies only `classpath:db/migration`. The development-only demo-user migration under `db/demo` is not included.

## 2. Generate a strong JWT secret

In PowerShell, generate a random 32-byte (or longer) secret and keep it private:

```powershell
$bytes = New-Object byte[] 48
[System.Security.Cryptography.RandomNumberGenerator]::Fill($bytes)
$JWT_SECRET = [Convert]::ToBase64String($bytes)
$JWT_SECRET
```

Copy the output temporarily; add it only to Render as `JWT_SECRET`. Do not commit it or put it in a tracked `.env` file.

## 3. Deploy from the GitHub repository

1. Push the deployment changes to `main`.
2. In Render, choose **New + → Blueprint**.
3. Connect the GitHub repository `manikantapillutla/citizen-services-grievance-portal`.
4. Render detects the root `render.yaml`. Review the proposed service.
5. Enter the following values when prompted for the unsynced variables:

   | Variable | Value |
   |---|---|
   | `DB_URL` | JDBC URL from Neon, including `?sslmode=require` |
   | `DB_USERNAME` | Neon database role/user |
   | `DB_PASSWORD` | Neon database password |
   | `JWT_SECRET` | Random secret generated above |

6. Create the Blueprint and wait for the Docker build and deploy to finish.
7. In the Render service settings, confirm the health check path is `/actuator/health`. The Blueprint already declares it.
8. Open the service's `onrender.com` URL. The React app and API should share that same origin.

The application reads Render's `PORT` environment variable. Do not set a fixed port in the Render dashboard. Leave `COOKIE_SECURE` at its default `true`; do not activate the `dev` Spring profile.

## 4. Verify the deployment

Replace `YOUR-SERVICE.onrender.com` with the URL shown in Render:

```powershell
$BASE = "https://YOUR-SERVICE.onrender.com"
Invoke-RestMethod "$BASE/actuator/health"
Invoke-RestMethod "$BASE/api/v1/system/info"
```

Expected: the health endpoint reports `UP`, and the system-info endpoint returns the application's public API metadata. Then check these browser paths directly (including refreshing each page):

- `/login`
- `/register`
- `/register/success`
- `/admin/departments`
- `/admin/catalogue/categories`
- `/admin/catalogue/subcategories`

The frontend currently has only the screens documented in the implementation status section of the root README. A successful deployment does not mean all planned portal screens are complete.

## 5. Free-tier behaviour and limitations

- Render Free web services spin down after 15 minutes without inbound traffic. The first request after sleeping can take about a minute while the service starts.
- Render free instances have limited CPU/RAM and are intended for testing, hobby projects, and previews, not production workloads.
- Neon Free currently includes monthly compute and network quotas and a 1 GB storage allowance per project. Monitor usage in the Neon console.
- A free database or service is not a backup strategy. Export important demo data and test restore procedures before relying on it.
- Free-tier quotas and policies can change; review the provider pages linked below before deployment.

## Provider documentation

- [Render free services and limitations](https://render.com/docs/free)
- [Render Docker deployments](https://render.com/docs/docker)
- [Render Blueprints](https://render.com/docs/blueprint-spec)
- [Render health checks](https://render.com/docs/health-checks)
- [Neon plans and quotas](https://neon.com/docs/introduction/plans)

## Troubleshooting

- **Build fails at `npm ci`:** confirm `frontend/package-lock.json` is committed and matches `frontend/package.json`.
- **Build fails at Maven packaging:** inspect the Render build log; the Docker build compiles Java 21 and skips tests because CI runs the test suite separately.
- **Database connection fails:** check that `DB_URL` starts with `jdbc:postgresql://`, includes the correct database/host, and includes `sslmode=require`; verify username/password.
- **JWT startup error:** set `JWT_SECRET` to a non-empty random value at least 32 bytes long.
- **Health check fails:** inspect Render runtime logs and confirm Flyway completed and the database is reachable.
- **First request is slow:** this is expected after a free service sleeps.
- **Never fix a deployment issue by enabling the `dev` profile or exposing demo-user seed data.**
