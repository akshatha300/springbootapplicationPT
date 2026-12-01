# Gather — Event Management

Spring Boot 3 / Java 17 REST API, MySQL persistence, and a React + Vite frontend.

## Requirements

- JDK 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8+

## Start MySQL

Create a database and account (or use your existing MySQL account):

```sql
CREATE DATABASE event_management;
```

The app loads optional local settings from a root `.env` file (kept out of Git) and otherwise uses environment variables. It expects `event_app` to have access to the `event_management` database. Hibernate creates/updates the tables on startup.

This machine's MySQL root account requires a password. Set `DB_PASSWORD` before launching Spring Boot; otherwise the API fails to connect to MySQL and the browser cannot sign in or load events.

If you do not know the local MySQL root password, open PowerShell **as Administrator**, change to this project directory, and run:

```powershell
.\scripts\setup-local-mysql.ps1
```

The script briefly stops and restarts the `MySQL80` service, resets the root password, creates the `event_management` database and a restricted `event_app` account, and writes the app credentials to the Git-ignored `.env` file. It preserves existing databases. Save the new root password printed by the script. Then run `EventManagementApplication` in IntelliJ; the app reads `.env` automatically.

## Start the API

From the project root:

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-mysql-password"
$env:JWT_SECRET = "replace-with-a-long-random-secret-of-at-least-32-bytes"
mvn spring-boot:run
```

API listens on `http://localhost:8080`. `JWT_SECRET` must be a strong secret of 32 bytes or longer in a real deployment. The token lifetime defaults to 24 hours and can be changed with `JWT_EXPIRATION_MS`.

## Start the React client

In another terminal, from the project root (or `frontend`):

```powershell
npm install
npm run dev
```

Open `http://localhost:5173`. The Vite dev server proxies `/api` to the Spring Boot server at `http://localhost:8080`, so the backend must be running for login, registration, or event data. If the API is unavailable, the page now shows a backend connection message and a retry option. Set `VITE_API_URL` before starting Vite only if you need to point the client at a different API origin.

## Roles

Registration always assigns `USER`; role selection is intentionally not exposed to the public signup form. An administrator grants organizer access after signup:

```sql
UPDATE users SET role = 'ORGANIZER' WHERE email = 'host@example.com';
```

Grant `ADMIN` only to a trusted account. Log out and log back in after changing a role so the new JWT reflects it. Organizers can create events and manage only events they own. Admins can manage any event. Authenticated users can join/leave events and view their own joined events; event listings and detail pages are public.

## REST API

All request/response bodies are JSON. Authenticated calls send `Authorization: Bearer <token>`.

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register (`name`, `email`, `password`) and return JWT |
| POST | `/api/auth/login` | Public | Login (`email`, `password`) and return JWT |
| GET | `/api/events` | Public | List events, ordered by start time |
| GET | `/api/events/{id}` | Public | Event details |
| POST | `/api/events` | Organizer/Admin | Create event |
| PUT | `/api/events/{id}` | Owner/Admin | Update event |
| DELETE | `/api/events/{id}` | Owner/Admin | Delete event |
| POST | `/api/events/{id}/attendees` | Signed in | Join an event |
| DELETE | `/api/events/{id}/attendees` | Signed in | Leave an event |
| GET | `/api/events/mine` | Signed in | List events you joined |

Event JSON fields: `title`, `description`, `location`, `startsAt`, `endsAt` (ISO 8601 timestamps), `capacity`. Registration requires a name, email, and password of at least 8 characters. Error responses use `{ "message": "..." }`.

## Postman quick start

1. `POST http://localhost:8080/api/auth/register` with `{"name":"Alex","email":"alex@example.com","password":"password123"}`.
2. Copy `token` from the response. Add `Authorization: Bearer <token>` for protected calls.
3. Promote the account to `ORGANIZER` using the SQL above and log in again.
4. `POST /api/events` with an event JSON body, then use its ID to join, leave, edit, or delete.
