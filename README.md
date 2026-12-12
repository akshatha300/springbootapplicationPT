# Gather — Event Discovery and Management

Gather is a Spring Boot 3 / Java 17 API, a React 18 + Vite client, and a MySQL database. The client is served at `http://localhost:5173`; the API listens at `http://localhost:8080`.

## Start the application

Prerequisites: JDK 17+, Maven, Node.js 18+, and MySQL. Configure the root `.env` file with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and a unique `JWT_SECRET` of at least 32 bytes. Keep that file private; it is excluded from Git. Optional SMTP settings enable email notifications.

In one terminal, from the project root:

```powershell
mvn spring-boot:run
```

In another terminal:

```powershell
npm install
npm run dev
```

Then open `http://localhost:5173`. Vite proxies API and uploaded-image requests to the backend. The API validates the database schema at startup. Flyway applies versioned migrations and preserves existing data; do not use `ddl-auto=create` or drop the database.

## Roles and access

Public registration always creates a `USER`. Users discover events, bookmark them, register/cancel, review attended events, and maintain a profile. `ORGANIZER` accounts can create and manage their own events, posters, and participant lists. `ADMIN` accounts can manage platform users, roles, events, and activity.

To grant a role, run this statement in MySQL Workbench using the account email you intend to promote, then sign out and sign in again so the JWT contains the updated role:

```sql
UPDATE users SET role = 'ORGANIZER' WHERE email = 'host@example.com';
-- For the trusted administrator account, use role = 'ADMIN'.
```

Only trusted accounts should receive `ADMIN`. If the application has no administrator yet, promote your own account by replacing the example email and role in the SQL. Never expose admin role selection in public signup.

## Main features

- Public landing page, event discovery, search, category/date/location/type filters, sorting, pagination, featured and recommended events.
- Event detail pages with organizer, capacity, seat availability, deadline, similar events, and registration actions.
- JWT authentication, BCrypt password hashing, role-based endpoint protection, CORS configuration, and ownership checks.
- User dashboard for registrations, cancellations/history, bookmarks, profile details, and avatar uploads.
- Organizer workspace for event CRUD, poster uploads, registration lists, and summary statistics.
- Admin workspace for platform statistics, user/role management, event management, and activity history.
- Database-enforced relationships, unique registration/bookmark/review constraints, and transaction-based capacity protection.
- Optional confirmation email integration when SMTP is configured.

## Database changes

On a new database Flyway creates the baseline schema. On the existing application, the migration chain baselines the original schema and adds categories, event metadata, registrations, bookmarks, reviews, profiles, notifications, and admin activity. Legacy attendee rows are copied into registrations. Existing user and event rows are retained. Back up your database before applying migrations to another environment.

Uploads are stored under `uploads/` by default and served at `/uploads/**`. Set `APP_UPLOAD_DIR` to use another persistent folder. Uploads are limited to 5 MB and validated by the backend.

## API overview

All endpoints are under `/api`; authenticated requests send `Authorization: Bearer <JWT>`.

| Area | Endpoints | Access |
|---|---|---|
| Authentication | `POST /auth/register`, `POST /auth/login` | Public |
| Discovery | `GET /events`, `/events/categories`, `/events/featured`, `/events/recommended`, `GET /events/{id}` | Public (recommendations require login) |
| Registration | `POST/DELETE /events/{id}/registrations`, `GET /events/mine/registrations` | Signed in |
| Bookmarks | `POST/DELETE /events/{id}/bookmarks`, `GET /events/mine/bookmarks` | Signed in |
| Reviews | `POST /events/{id}/reviews`, `GET /events/{id}/reviews` | Signed in to review; public to read |
| Profile | `/users/me/dashboard`, `/users/me/profile`, `/users/me/avatar` | Signed in |
| Event management | `/events` CRUD, poster upload, participant list, summary | Organizer (owned events) or admin |
| Administration | `/admin/**` | Admin |

For current request and response schemas, see the DTOs and controllers under `src/main/java/com/example/events`.

## Verify the integrated app

With MySQL and the API running, execute the smoke workflow from the project root:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\smoke-test-platform.ps1
```

It creates temporary accounts/events, checks authentication, access rules, CRUD, capacity, duplicate prevention, bookmarks, cancellation, reviews, and admin controls, then removes its temporary data.
