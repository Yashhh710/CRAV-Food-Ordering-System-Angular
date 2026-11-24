# CRAV (Royalfare) – Angular + Spring Boot

Migration of the original Node/Express + static-HTML project to:

| Layer | Technology |
|---|---|
| Frontend | Angular 22 (standalone components, signals), TypeScript, HTML, CSS |
| Backend | Java 17, Spring Boot 3.4.0, Spring Web, Spring Data JPA |
| Database | SQLite via Hibernate / JPA |
| Build | Gradle (wrapper included) for the backend, Angular CLI for the frontend |

Only technologies the original app actually used were kept: **Spring Security + JWT + BCrypt** (customer and staff
sign-in, roles/permissions), **QR codes** (ZXing – demo UPI payment and reservation tickets), **SMTP mail** (OTP e-mails)
and **Chart.js** (admin dashboard). Nothing else was added.

## Run it

Requirements: JDK 17+, Node 22+.

```bash
# 1. build the Angular app
cd frontend
npm install
npm run build            # outputs to frontend/dist/frontend/browser

# 2. start the backend (serves the API and the built Angular app, like the original Express server)
cd ../backend
./gradlew bootRun        # http://localhost:5001
```

Development with hot reload: `./gradlew bootRun` in `backend/`, and `npm start` in `frontend/`
(http://localhost:4200, `/api` is proxied to port 5001 by `proxy.conf.json`).

## Configuration (environment variables – see `backend/src/main/resources/application.properties`)

| Variable | Purpose | Default |
|---|---|---|
| `PORT` | HTTP port | `5001` |
| `DB_FILE` | SQLite file | `data/royalfare.db` |
| `JWT_SECRET`, `JWT_REFRESH_SECRET` | token signing keys | dev defaults – **set your own** |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASS`, `EMAIL_FROM` | OTP e-mails (optional – otherwise the OTP is printed in the server log) | – |
| `BASE_URL` | public URL used inside QR codes | derived from the request |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | bootstrap Super Admin created on first start | original demo account |

On first start the database is seeded exactly like the original: Super Admin, restaurant settings, categories +
products (from the bundled menu), sample inventory and coupons.

## Project layout

```
frontend/src/app
  core/      services: auth, cart, checkout, API, template behaviours (port of app.js), style loader
  shared/    mini-cart, product-card directive, toast/modal layer
  pages/     one component per original HTML page (same markup, same URLs, e.g. /menu.html)
frontend/public/assets   original CSS, fonts, images, vendor scripts, menu data (unchanged)
backend/src/main/java/com/royalfare
  db/        JPA entities (one table per original collection) + repositories
  security/  JWT, role/permission rules, rate limiting
  web/       customer-facing REST controllers      admin/  staff REST controllers
```
