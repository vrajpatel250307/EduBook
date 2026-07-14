# EduBook

A medical and engineering PDF book reading app for Android, with a Spring Boot backend, Google Drive PDF storage, offline reading, and a built-in AI assistant.

---

## Stack

| Layer | Technology |
|---|---|
| Android | Kotlin · Jetpack Compose · Hilt · Room · Retrofit · WorkManager |
| Backend | Spring Boot 3.2 · Java 17 · PostgreSQL · JWT |
| Storage | Google Drive API (service account) |
| AI | Gemini (primary) → Groq → OpenRouter (auto-fallback) |

---

## Prerequisites

| Tool | Version | Notes |
|---|---|---|
| JDK | 17 | `java -version` should show 17 |
| Android Studio | Meerkat (2024.3+) | AGP 9.2.1 requires a recent AS |
| PostgreSQL | 14+ | Local or hosted (Railway, Render, Supabase free tier) |
| Google Drive API | — | Service account JSON (see below) |
| Maven | 3.9+ | `mvn -version` — or use `./mvnw` wrapper |

---

## 1 · Backend setup

### 1a — PostgreSQL

```sql
-- Run once as superuser
CREATE DATABASE edubook;
CREATE USER edubook_user WITH PASSWORD 'your_password_here';
GRANT ALL PRIVILEGES ON DATABASE edubook TO edubook_user;
```

### 1b — Google Drive service account

1. Go to [Google Cloud Console](https://console.cloud.google.com/) → Create project → Enable **Google Drive API**
2. IAM & Admin → Service Accounts → Create → Download JSON key
3. Rename the file to `credentials.json` and place it in the project root (next to `pom.xml`)
4. Create a Drive folder called **"EduBook PDFs"** and share it with the service account email (Editor access)

### 1c — Configure `application.properties`

Edit `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/edubook
spring.datasource.username=edubook_user
spring.datasource.password=your_password_here

jwt.secret=REPLACE_WITH_64_CHAR_RANDOM_STRING   # openssl rand -base64 48

gemini.api.key=YOUR_GEMINI_KEY      # https://aistudio.google.com → Get API Key (free)
groq.api.key=YOUR_GROQ_KEY          # https://console.groq.com → API Keys (free)
openrouter.api.key=YOUR_OR_KEY      # https://openrouter.ai → Keys (free tier)
```

### 1d — Run the backend

```bash
# From project root (where pom.xml lives)
./mvnw spring-boot:run

# Or build and run the JAR
./mvnw clean package -DskipTests
java -jar target/backend-1.0.0.jar
```

The server starts on **http://localhost:8080**.  
Admin panel: **http://localhost:8080/admin** (log in with the default admin credentials below).

---

## 2 · Android setup

### 2a — Point to your backend

Open `app/src/main/java/com/vraj/edubook/util/Constants.kt`:

```kotlin
// For Android emulator (default — maps to host machine's localhost)
private const val BASE_URL_DEBUG = "http://10.0.2.2:8080/"

// For physical device on the same Wi-Fi:
// private const val BASE_URL_DEBUG = "http://192.168.x.x:8080/"

// For production (must be HTTPS):
private const val BASE_URL_RELEASE = "https://api.yourdomain.com/"
```

### 2b — Build and run

1. Open the root `EduBook/` folder in Android Studio
2. Wait for Gradle sync to finish
3. Select an emulator or connected device → ▶ Run

### 2c — Build release APK

```bash
# From the EduBook/ root
./gradlew assembleRelease

# Signed APK location:
# app/build/outputs/apk/release/app-release.apk
```

To sign the APK, add a `signingConfigs` block to `app/build.gradle.kts` pointing to your keystore.  
Generate a keystore: `keytool -genkey -v -keystore edubook.jks -keyalg RSA -keysize 2048 -validity 10000 -alias edubook`

---

## 3 · Adding books (Admin panel)

1. Open **http://localhost:8080/admin** in a browser
2. Log in with the default admin credentials (see below)
3. Click **+ Add Book**
4. Fill in the form:
   - **Title**, **Category** (Medical / Engineering) are required
   - **Google Drive File ID**: upload the PDF to your "EduBook PDFs" Drive folder → Share → "Anyone with link" → copy the ID from the URL (`drive.google.com/file/d/**FILE_ID**/view`)
   - Paste only the `FILE_ID` portion
5. Click **Submit Book**

Students see the book immediately in the Android app (after the next refresh).

To hide a book from students without deleting it: click **Hide** on the books list.

---

## 4 · Default admin credentials

| Field | Value |
|---|---|
| Email | `admin@edubook.com` |
| Password | `Admin@123` |

**Change this password immediately after first login in production.**

The admin account is created automatically on first startup by `AdminDataInitializer.java`. It will not overwrite an existing account.

---

## 5 · Production deployment

### Recommended free hosting options

| Provider | Free tier | Notes |
|---|---|---|
| [Railway](https://railway.app) | $5/month credit | PostgreSQL included, easy JAR deploy |
| [Render](https://render.com) | 750 hrs/month | Spins down after inactivity — add a ping cron |
| [Oracle Cloud Free Tier](https://www.oracle.com/cloud/free/) | Always free (2 VMs) | Most powerful; requires manual setup |

### Deployment checklist

- [ ] Set `SPRING_PROFILES_ACTIVE=prod` environment variable
- [ ] Set all `${...}` environment variables from `application-prod.properties`
- [ ] `jwt.secret` is a random 64-char string (`openssl rand -base64 48`)
- [ ] `spring.jpa.hibernate.ddl-auto=validate` (not `update`) — run schema migration first
- [ ] `google.drive.credentials.path` points to the credentials JSON on the server
- [ ] Backend is behind HTTPS (Nginx reverse proxy or provider's built-in TLS)
- [ ] Change `BASE_URL_RELEASE` in `Constants.kt` to your production HTTPS URL
- [ ] Change admin password from the default

### Generate production JWT secret

```bash
openssl rand -base64 48
# Output example (use this as jwt.secret):
# 7Fk3mNpQwRtXvYzAb2CdEfGhIjKlMnOpQrStUvWxYz01
```

---

## 6 · Project structure

```
EduBook/
├── app/                          # Android app
│   └── src/main/java/com/example/edubook/
│       ├── data/                 # Room, Retrofit, DataStore, repositories
│       ├── di/                   # Hilt modules
│       ├── domain/               # Domain models + mappers
│       ├── navigation/           # NavGraph + Screen sealed class
│       ├── ui/                   # Compose screens + ViewModels
│       │   ├── auth/             # Login, Register, ForgotPassword
│       │   ├── book/             # BookDetailScreen
│       │   ├── home/             # HomeScreen
│       │   ├── library/          # OfflineLibraryScreen
│       │   ├── profile/          # ProfileScreen
│       │   ├── reader/           # ReaderScreen + AI assistant sheet
│       │   └── components/       # BookCard, ShimmerEffect, AuthComponents
│       ├── util/                 # Constants
│       └── worker/               # DownloadWorker (WorkManager)
│
└── src/main/java/com/edubook/backend/    # Spring Boot backend
    ├── config/                   # SecurityConfig, AdminDataInitializer
    ├── controller/               # REST controllers + AdminController
    ├── dto/                      # Request/response DTOs
    ├── entity/                   # JPA entities (User, Book, Download, …)
    ├── exception/                # EduBookException, GlobalExceptionHandler
    ├── repository/               # Spring Data JPA repositories
    ├── security/                 # JwtFilter, UserDetailsServiceImpl
    ├── service/                  # Business logic + AI providers
    └── util/                     # JwtUtil, AuthUtil
```

---

## 7 · API reference (summary)

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | None | Register new user |
| POST | `/api/auth/login` | None | Login → JWT tokens |
| POST | `/api/auth/forgot-password` | None | Send OTP email |
| POST | `/api/auth/refresh-token` | None | Refresh access token |
| POST | `/api/auth/logout` | JWT | Invalidate tokens |
| GET | `/api/books` | JWT | Paginated book list |
| GET | `/api/books/search?q=` | JWT | Full-text search |
| GET | `/api/books/featured` | JWT | Top 10 by downloads |
| GET | `/api/books/{id}/download` | JWT | Streaming PDF |
| GET/POST | `/api/progress/{bookId}` | JWT | Reading progress |
| GET/POST | `/api/bookmarks/{bookId}` | JWT | Bookmarks |
| GET/POST | `/api/annotations/{bookId}` | JWT | Annotations |
| POST | `/api/ai/ask` | JWT | AI question (Gemini→Groq→OpenRouter) |
| GET | `/admin/books` | Admin session | Book management UI |

---

## 8 · License

MIT — free to use, modify, and distribute.
