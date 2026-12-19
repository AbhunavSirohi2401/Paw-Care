# PawCare – One Platform for Every Paw

Pet care, veterinary services and animal welfare platform, built from *Create Pet App Documentation.pdf*.

- **Backend:** Java 21, Spring Boot 3.5 modular monolith, PostgreSQL 16, Flyway, JWT (access + rotating refresh tokens)
- **Frontend:** React 19 + TypeScript, MUI 7, TanStack Query, React Router (lazy-loaded pages, about 250 KB gzipped first load)
- **Runs as:** one Docker image serving UI and API from the same URL, or separate UI (nginx) and API containers locally

## Run it locally (Docker only, nothing else needed)

```bash
docker compose up --build
```
- UI: http://localhost:3000
- API docs (Swagger): http://localhost:8080/swagger-ui.html
- Postgres: `localhost:5433` (user/pass/db `pawcare`)

Locally, `docker compose up` runs in **demo mode** (`SEED_MODE=demo`) with fictional sample data for presentations. Every demo account uses the password **`PawCare@123`**:

| Role | Email | Try |
|---|---|---|
| Pet owner | `owner@pawcare.demo` | Pets Bruno and Misty, health timeline, book a vet, order medicine, adopt |
| Pet owner | `rahul@pawcare.demo` | Second owner (Bengaluru) |
| Veterinarian | `doctor@pawcare.demo` | Appointment queue, complete a visit, write a prescription and reminder, availability |
| Hospital manager | `hospital@pawcare.demo` | Associate doctors, hospital appointments, services |
| Lab manager | `lab@pawcare.demo` | Test catalogue, bookings, upload reports |
| Pharmacist | `pharmacy@pawcare.demo` | Inventory, prescription-checked orders |
| Shelter lead | `shelter@pawcare.demo` | Adoption listings and applications |
| Groomer | `grooming@pawcare.demo` | Grooming and training services |
| Seller | `seller@pawcare.demo` | Marketplace listings (moderated) |
| Disease desk | `alerts@pawcare.demo` | Review reports, draft, verify and publish alerts |
| Admin | `admin@pawcare.demo` | Verification queue (`newdoctor@` is pending), moderation, users, audit log |

### Developing without Docker for the app
```bash
docker compose up -d db                       # database only
cd backend && mvn spring-boot:run             # API on :8080
cd frontend && npm install && npm run dev     # UI on :5173 (proxies /api to :8080)
```

### Smoke test (19 end-to-end API checks)
```bash
python3 scripts/smoke_test.py http://localhost:8080
```
It covers auth, data isolation between users, double-booking (including 6 concurrent requests for one slot), the visit → prescription → pharmacy order flow, disease-alert verification rules, admin verification gating, marketplace policy and refresh-token reuse detection.

## Deploy for free (real users)
Deployments run in **launch mode**: no fictional data and an admin account from your settings. Follow **[docs/DEPLOYMENT.md](docs/DEPLOYMENT.md)** step by step:
- **Option A:** Render (free Docker web service) + Neon (free Postgres) + a keep-warm monitor. Public HTTPS link in about 15 minutes.
- **Option B:** Oracle Cloud Always Free ARM VM + `docker-compose.prod.yml` + Caddy auto-HTTPS. Always on, no cold starts.

## Modules (`backend/src/main/java/com/pawcare`)

| Module | Responsibility |
|---|---|
| `identity`, `security` | Registration, login, refresh rotation, password reset, roles, rate limiting |
| `pet`, `medicalrecord` | Pet profiles, medical records, prescriptions, vaccination reminders, health timeline |
| `doctor`, `appointment`, `review` | Vet profiles, weekly availability and blocked dates, slot engine, booking lifecycle, reviews |
| `organization` | Hospitals, labs, pharmacies, welfare hubs, service providers, staff, services |
| `laboratory`, `pharmacy` | Test catalogue and bookings, reports; medicine inventory and orders with prescription checks |
| `adoption`, `marketplace` | Adoption/foster and lost & found; moderated pet marketplace with policy rules |
| `disease` | Community reports → expert review → verified/confirmed alerts with sources → regional notifications |
| `disease.news` | Automatic news monitoring (Google News RSS, optional GDELT) → "In the news – not verified" feed → desk can dismiss or turn into a draft alert |
| `community`, `knowledge` | Communities, posts, comments, likes, reporting; vet-written articles |
| `notification`, `audit`, `admin`, `scheduler`, `seed` | In-app and email notifications, audit trail, admin console, reminder jobs, demo data |

Key safeguards:
- Double-booking is prevented by a PostgreSQL exclusion constraint, not only by application checks.
- Pet data is visible only to the owner, to vets with an appointment, and to audited admins.
- Unverified doctors and organisations are hidden from public search.
- CONFIRMED disease alerts cannot be published without a source.

## Configuration (environment variables)
| Variable | Default | Notes |
|---|---|---|
| `DATABASE_URL` | `jdbc:postgresql://localhost:5433/pawcare` | Also accepts `postgresql://user:pass@host/db` (Neon/Supabase style) |
| `JWT_SECRET` | dev value | **Set in production**, 32+ chars |
| `SEED_MODE` | `demo` (local) / `launch` (deploy) | `demo`: fictional sample data on an empty DB. `launch`: no fictional data, starter articles + communities. `none`: nothing |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` / `ADMIN_NAME` | unset | Creates the first administrator on start-up if that email has no account (password 12+ chars) |
| `SUPPORT_EMAIL` | unset | Shown on the Terms / Privacy pages |
| `BREVO_API_KEY` | unset | Sends email through Brevo's HTTP API (preferred on hosts that block SMTP) |
| `DEMO_PASSWORD` | `PawCare@123` | Demo mode only |
| `CORS_ALLOWED_ORIGINS` | localhost | Only needed if UI and API are on different domains |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `MAIL_FROM` | unset | SMTP alternative to Brevo. With neither configured, email is off (in-app notifications still work) |
| `FRONTEND_URL` | Render URL or localhost | Used in email links |
| `APP_TIMEZONE` | `Asia/Kolkata` | Slot and reminder times |
| `NEWS_FEED_ENABLED` | `true` | Hourly disease-news fetch. Needs outbound HTTPS |
| `NEWS_FEED_INTERVAL` | `PT60M` | ISO-8601 duration between fetches |
| `NEWS_GDELT_ENABLED` | `false` | Adds GDELT as a second source; GDELT rate-limits busy/shared IPs (HTTP 429) |
| `NEWS_MAX_AGE_DAYS` / `NEWS_NOTIFY_MAX_AGE_HOURS` | `14` / `48` | Oldest story kept / oldest story that triggers a notification |

### Automatic disease news feed
Every hour the backend searches public news for 9 animal diseases (bird flu, lumpy skin, swine fever, foot-and-mouth, rabies, parvovirus, distemper, anthrax, glanders). It keeps only headlines that name both the disease and an Indian state or major city.
- Matching items appear on **Health Alerts → "In the news – not verified by PawCare"** with a link to the original article.
- Opted-in users in that state get **at most one in-app notice per disease per day**, worded "News report (not verified)", and only for stories under 48 hours old.
- The disease desk reviews items under **Alert desk → News feed**. "Create draft alert" makes an unpublished *Suspected* alert with the article as its source; "Dismiss" hides an irrelevant item.

Only the headline, link, publisher and date are stored, never article text. News reports can be wrong or out of date, which is why they are always labelled unverified. Check Google News' and GDELT's terms of use before commercial launch.

> Demo disease alerts are fictional and labelled **[Demo data]**. Marketplace and adoption rules are product safeguards and **not legal advice**. Validate them against the laws that apply where you operate.
