# CRAV – Food Ordering and Delivery Management System

A production-ready food ordering, table reservation, and restaurant management platform engineered with **Angular 22** and **Spring Boot 3.4** on **Java 17**, backed by an embedded **SQLite** datastore.

---

## 1. Technology Stack

| Layer | Technologies & Libraries |
|---|---|
| **Frontend** | Angular 22 (Standalone Components, Signals, Reactive Architecture), TypeScript, HTML5, CSS3, Bootstrap 5, FontAwesome |
| **Backend** | Java 17, Spring Boot 3.4.0, Spring Security (Stateless JWT Authentication), Spring Data JPA, Hibernate Community SQLite Dialects |
| **Database** | SQLite via HikariCP and `sqlite-jdbc` |
| **Build & Tooling** | Gradle 8.11 (wrapper included), Node.js (v22+ or v26), Angular CLI |
| **Containerization** | Multi-stage Docker build (Alpine Linux runtime) |
| **Deployment** | Render Web Service (Docker runtime with Persistent Disk support) |

---

## 2. Project Architecture & Layout

```text
CRAV-Food-Ordering-System/
├── .env                     # Local environment variables (IGNORED by Git)
├── .env.example             # Template environment variables with placeholders
├── .gitignore               # Strict exclusion rules for secrets, DBs, and builds
├── .dockerignore            # Excludes build caches and secrets from Docker images
├── Dockerfile               # Multi-stage production container for Render
├── README.md                # Project architecture and setup manual
│
├── frontend/                # Angular 22 Client Application
│   ├── src/app/
│   │   ├── core/            # Authentication, Cart, Checkout, and API services
│   │   ├── shared/          # Mini-cart, Product directives, UI modals
│   │   └── pages/           # Customer pages (menu, cart, orders) & Admin portal
│   ├── public/              # Static assets, branding, and styling
│   └── angular.json         # Angular build configuration
│
└── backend/                 # Spring Boot 3.4 Backend Server
    ├── build.gradle         # Dependencies & toolchain configuration
    ├── gradlew              # Unix Gradle wrapper executable
    └── src/main/
        ├── java/com/royalfare/
        │   ├── RoyalfareApplication.java   # Main entry point with .env loader
        │   ├── admin/                      # Operational & administrative REST APIs
        │   ├── db/                         # JPA entities & repositories
        │   ├── security/                   # JWT service, filters, role permissions
        │   ├── service/                    # Audit, Seeder, QR, and Email services
        │   └── web/                        # Public & customer REST APIs
        └── resources/
            ├── application.properties      # Centralized application properties
            └── seed/                       # Default menu and delivery boy catalog
```

---

## 3. Prerequisites

- **Java JDK**: Version 17 or higher (`openjdk@17` recommended).
- **Node.js**: Version 22.22.3+ or Node 26 LTS (`node -v`).
- **Git**: Installed and configured.
- *(Optional)* **Docker**: If building or running via container locally.

---

## 4. Local Setup & Environment Configuration

### Step 1: Create the `.env` File
Copy the provided `.env.example` file to create your local `.env` at the root of the project:

```bash
cp .env.example .env
```

Ensure your `.env` contains secure values:
- `PORT`: Server port (default `5001`).
- `DB_FILE`: `data/royalfare.db`.
- `JWT_SECRET`: 256-bit cryptographically secure key (minimum 32 characters).
- `JWT_REFRESH_SECRET`: Separate 256-bit key (must not match `JWT_SECRET`).
- `ADMIN_EMAIL` & `ADMIN_PASSWORD`: Credentials for the initial Super Admin.

> **Note on .env loading**: Spring Boot includes an automated loader in `RoyalfareApplication.java` that reads `.env` from either the repository root or the `backend/` directory when run locally. In production, variables are read from system environment variables.

---

## 5. Running the Application Locally

### Method A: Single Command Full-Stack (Recommended)

1. **Build the Angular frontend:**
   ```bash
   cd frontend
   npm install
   npm run build
   cd ..
   ```

2. **Run the Spring Boot Backend:**
   ```bash
   cd backend
   JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./gradlew bootRun
   ```

3. **Access the Application:**
   Open your browser and navigate to:
   👉 **[http://localhost:5001](http://localhost:5001)**
   *(The Spring Boot server serves both the REST API and the Angular SPA).*

---

### Method B: Development Mode (Hot Reloading)

If developing the frontend and backend simultaneously:

1. **Terminal 1 (Backend API):**
   ```bash
   cd backend
   JAVA_HOME=/opt/homebrew/opt/openjdk@17 ./gradlew bootRun
   ```

2. **Terminal 2 (Angular Dev Server):**
   ```bash
   cd frontend
   npm start
   ```
   Open **[http://localhost:4200](http://localhost:4200)**. All `/api` requests are automatically proxied to port `5001`.

---

## 6. SQLite Database Management & Inspection

- **Local Database Location**: `backend/data/royalfare.db` (or relative path specified by `DB_FILE`).
- **Viewing the Database**:
  1. Download **[DB Browser for SQLite](https://sqlitebrowser.org/)**.
  2. Open the file `data/royalfare.db` in DB Browser.
  3. Browse tables: `users`, `products`, `orders`, `categories`, `coupons`, `settings`, etc.
- **Backup & Restore**:
  - Backup: `cp data/royalfare.db data/royalfare.db.backup`
  - Restore: `cp data/royalfare.db.backup data/royalfare.db`

---

## 7. Docker Build & Testing

Build the container image locally using the multi-stage Dockerfile:

```bash
docker build -t crav-food-system .
```

Run the container:
```bash
docker run -d -p 5001:5001 \
  -e JWT_SECRET="your_secure_access_secret_key_here" \
  -e JWT_REFRESH_SECRET="your_secure_refresh_secret_key_here" \
  -e ADMIN_EMAIL="admin@crav.example" \
  -e ADMIN_PASSWORD="YourStrongAdminPassword123!" \
  -e DB_FILE="/app/data/royalfare.db" \
  --name crav-app crav-food-system
```

---

## 8. Deploying on Render (Docker Web Service)

Deploying CRAV to Render requires a **Web Service** using the Docker runtime.

### Step 1: Push Changes to GitHub
Push your commits to your GitHub repository:
```bash
git add .
git commit -m "Configure production environment, JWT security, and Docker deployment"
git push origin main
```

### Step 2: Create a New Web Service on Render
1. Log in to [dashboard.render.com](https://dashboard.render.com).
2. Click **New +** → **Web Service**.
3. Select your repository: `Yashhh710/CRAV-Food-Ordering-System`.
4. Configure service settings:
   - **Name**: `crav-food-ordering-system`
   - **Language / Runtime**: **Docker**
   - **Region**: Choose the closest region (e.g., Singapore, Frankfurt, Oregon).
   - **Branch**: `main`

### Step 3: Configure Persistent Disk (Important for SQLite)
> [!IMPORTANT]
> To prevent SQLite database data from resetting on container restarts, attach a Persistent Disk.
> Persistent Disks require a paid Render plan (Starter or higher). If deploying on the free tier, note that the database will re-seed on spin-down.

1. In your Web Service settings, navigate to **Disks**.
2. Click **Add Disk**:
   - **Name**: `crav-db-storage`
   - **Mount Path**: `/var/data`
   - **Size**: `1 GB` (or desired size)

### Step 4: Configure Production Environment Variables
Navigate to the **Environment** tab in your Render Web Service and add the following keys:

| Key | Example / Description |
|---|---|
| `PORT` | *(Render provides this automatically; default 5001)* |
| `DB_FILE` | `/var/data/royalfare.db` |
| `FRONTEND_DIR` | `/app/public` |
| `BASE_URL` | `https://your-render-app-name.onrender.com` |
| `JWT_SECRET` | *(64-byte random hex string: `openssl rand -hex 64`)* |
| `JWT_REFRESH_SECRET` | *(Distinct 64-byte random hex string)* |
| `ADMIN_EMAIL` | `admin@crav.example` |
| `ADMIN_PASSWORD` | `YourStrongAdminPassword!` |
| `SMTP_HOST` | `smtp.gmail.com` |
| `SMTP_PORT` | `587` |
| `SMTP_USER` | `your_smtp_email@gmail.com` |
| `SMTP_PASS` | `your_gmail_app_password` |
| `EMAIL_FROM` | `"CRAV" <no-reply@crav.example>` |

Click **Save Changes**. Render will automatically build the multi-stage Docker container and deploy the service.
