# SpotIt — Personal Item Finder

SpotIt is an **offline-first, native Android application** built in Kotlin and Jetpack Compose that helps you remember exactly where your physical belongings are stored—using photographs, hierarchical locations, offline voice notes, privacy-safe QR storage labels, and local reminders.

> Designed and engineered to demonstrate production-style native Android development (MVVM, Clean Architecture, Room, Hilt, Coroutines/Flow, CameraX, ML Kit, WorkManager, Retrofit/OkHttp, DataStore, FCM, Localization, and Testing).

---

## Key Features

- **Onboarding Flow** — 4-page walkthrough explaining registration, nested locations, offline voice notes, and QR box labels with a Skip button.
- **Home Dashboard** — Time-aware greeting, offline search bar, quick stats (Items / Categories / QR Boxes), Quick Add & Scan QR actions, category browsing, frequently accessed items, recently added items, recently used locations, and live sync status badge.
- **Item Management** — Add, edit, move, and delete items with confirmation dialogs. Supports multiple photos via **CameraX / Android Photo Picker**, custom user-created categories, comma-separated tags, and **app-private internal file storage** (compressed JPEG; images are never stored as blobs in Room).
- **Offline Voice Notes** — Record multiple M4A/AAC voice notes per item using **`MediaRecorder`**, play/pause/seek with progress using **`MediaPlayer`**, delete recordings, handle `RECORD_AUDIO` permission denial gracefully, and handle lifecycle interruptions (`ON_STOP`). **Items can be saved with only a name, category, and voice note—no photo or description required.** No AI/speech-to-text is used.
- **Hierarchical Storage Locations** — Mirror your real home (e.g., `Home → Bedroom → Cupboard → Top Drawer`). Prevents circular parent-child relationships (`wouldCreateCycle`) and safely unassigns items (`ForeignKey.SET_NULL`) if a location is deleted.
- **Offline Search & Filtering** — Searches locally across item name, description, tags, category name, storage box name, and full hierarchical location path. Includes suggestions, persisted recent searches, category/location filters, and sorting (Newest, Oldest, Name A–Z, Name Z–A).
- **QR Storage Box Labels** — Create storage boxes, generate privacy-safe QR codes encoding only opaque IDs (`spotit://box/BOX-XXXXXXXXXXXX`), share/print formatted label cards, and scan with **CameraX + ML Kit Barcode Scanning** (with invalid/unknown QR handling and manual code fallback).
- **Reminders & Local Notifications** — Optional reminders for borrowed items, document expiry, warranty expiry, and periodic checks, scheduled via **WorkManager** with local Android notification channels and deep links directly to item details. Works independently of Firebase.
- **Optional Cloud Backup & Sync** — Includes a **Node.js + Express + SQLite** backend (`backend/`) with Bearer token auth, request validation, timestamp-based conflict detection, and safe offline-first bidirectional merge via **Retrofit + OkHttp** with timeout & retry handling.
- **Firebase Cloud Messaging (FCM)** — `SpotItFirebaseMessagingService` ready for token registration, refresh, channels, and deep-linked push alerts (dormant until `google-services.json` is added).
- **Multilingual UI & Theme** — Full resource localization for **English (`en`)**, **Hindi (`hi`)**, and **Marathi (`mr`)**, plus System / Light / Dark Material 3 themes (warm white background, deep forest green `#1B4D3E` primary).
- **Settings & Privacy** — Language/theme switching, reminder notification toggle, optional cloud sync URL + Bearer token, JSON data export & share, privacy statement, and Delete All Personal Data (clears Room tables, photos, voice notes, and QR labels).

---

## Architecture

SpotIt follows **MVVM + Repository Pattern + Clean Separation of Layers**:

```
Jetpack Compose UI (feature/*)
        │  collects StateFlow<UiState> lifecycle-safely
        ▼
ViewModel (@HiltViewModel)
        │
        ▼
Use Cases / Pure Domain Logic (domain/usecase/*)
        │
        ▼
Repository Interfaces (domain/repository/*)
        │
   ┌────┴──────────────────────┐
   ▼                           ▼
Room Database + File Storage   Retrofit / OkHttp REST API
(Single Source of Truth)       (Optional Sync — backend/)
```

### Package Structure

```
app/src/main/java/com/example/spotit/
├── core/
│   ├── common/          # AppConstants, Resource, UiEvent
│   ├── designsystem/    # Color, Type, Shape, Theme, reusable Compose components
│   ├── navigation/      # SpotItRoutes, SpotItNavHost (bottom nav + deep links)
│   ├── permissions/     # Camera, mic, notification permission helpers
│   └── utils/           # ImageStorageManager, AudioStorageManager, VoiceRecorderManager,
│                        # VoicePlayerManager, QrCodeGenerator, NotificationHelper,
│                        # DataExportManager, LocaleManager, NetworkMonitor, DateUtils
├── data/
│   ├── fcm/             # SpotItFirebaseMessagingService
│   ├── local/
│   │   ├── dao/         # 7 Room DAOs
│   │   ├── database/    # SpotItDatabase, DatabaseMigrations, DatabaseSeeder
│   │   ├── entities/    # 7 Room entities with FKs & indexes
│   │   └── preferences/ # UserPreferencesDataStore
│   ├── mapper/          # Entity ↔ Domain mappers
│   ├── remote/
│   │   ├── api/         # SpotItApiService (Retrofit)
│   │   ├── dto/         # @Serializable DTOs
│   │   └── interceptor/ # AuthAndRetryInterceptor (dynamic base URL, Bearer auth, 5xx/IO retry)
│   ├── repository/      # Offline-first repository implementations
│   └── worker/          # ReminderWorker, ReminderScheduler, SyncWorker, SyncScheduler
├── di/                  # DatabaseModule, NetworkModule, RepositoryModule (Hilt)
├── domain/
│   ├── model/           # Domain data classes & enums
│   ├── repository/      # Repository interfaces
│   └── usecase/         # LocationHierarchyUseCases, SearchItemsUseCase,
│                        # QrValidationUseCase, ValidateItemUseCase
├── feature/
│   ├── onboarding/
│   ├── home/
│   ├── items/           # List, Add/Edit, Detail, Voice Note components
│   ├── locations/       # Hierarchy management + detail view
│   ├── search/          # Offline search, filters, sorting, history
│   ├── qr/              # Storage boxes list, label detail, ML Kit scanner
│   ├── reminders/       # Active/completed tabs + date/time editor
│   └── settings/        # Preferences, sync, export, privacy, delete all
├── MainActivity.kt
└── SpotItApplication.kt
```

---

## Database Schema (Room / SQLite)

Schema export is enabled at `app/schemas/`. Destructive migration fallback is **not** used.

| Table | Key Columns | Relationships & Indexes |
| --- | --- | --- |
| `categories` | `id`, `name` (UNIQUE), `icon`, `created_at` | Seeded with 8 default categories; users can add custom categories |
| `locations` | `id`, `name`, `parent_location_id`, `created_at`, `updated_at`, `sync_status` | Self-FK `parent_location_id → locations(id)` (`ON DELETE SET NULL`) |
| `storage_boxes` | `id`, `name`, `location_id`, `qr_code_id` (UNIQUE), `created_at` | FK `location_id → locations(id)` (`ON DELETE SET NULL`) |
| `items` | `id`, `name`, `category_id`, `location_id`, `box_id`, `description`, `image_paths`, `tags`, `access_count`, `created_at`, `updated_at`, `sync_status` | FKs: `category_id` (`RESTRICT`), `location_id` (`SET NULL`), `box_id` (`SET NULL`). Indexed on `name`, `category_id`, `location_id`, `box_id`, `created_at`, `access_count`, `sync_status` |
| `voice_notes` | `id`, `item_id`, `file_path`, `duration_ms`, `title`, `created_at`, `sync_status` | FK `item_id → items(id)` (`ON DELETE CASCADE`) |
| `reminders` | `id`, `item_id`, `title`, `reminder_date`, `reminder_type`, `is_completed`, `is_dismissed`, `created_at` | FK `item_id → items(id)` (`ON DELETE SET NULL`) |
| `search_history` | `id` (auto), `query` (UNIQUE), `searched_at` | Indexed on `searched_at` |

---

## Technology Stack

- **Language & Build:** Kotlin 2.2.10, Gradle 9.1.0 (Kotlin DSL), AGP 9.0.1, KSP 2.3.4, JDK 17 target
- **UI:** Jetpack Compose BOM `2025.06.01`, Material 3, Navigation Compose, Coil
- **Architecture & DI:** MVVM, Repository Pattern, Hilt (`hilt-android`, `hilt-navigation-compose`, `hilt-work`)
- **Storage:** Room `2.7.2`, SQLite, DataStore Preferences `1.1.7`, App-private internal storage + `FileProvider`
- **Async:** Kotlin Coroutines, `Flow`, `StateFlow`, lifecycle-aware collection
- **Camera & QR:** CameraX `1.4.2`, ML Kit Barcode Scanning `17.3.0`, ZXing `3.5.3`
- **Background & Push:** WorkManager `2.10.1`, Android Notification Channels, Firebase Cloud Messaging (optional)
- **Networking:** Retrofit `2.11.0`, OkHttp `4.12.0`, `kotlinx.serialization`
- **Backend:** Node.js (v24 built-in `node:sqlite`), Express 4, Helmet, CORS, dotenv
- **Testing:** JUnit 4, MockK, `kotlinx-coroutines-test`, Room in-memory tests, Compose UI tests, `node:test`

---

## Running the Android App

1. Open this folder in **Android Studio** (JDK 17+ / bundled JBR).
2. Ensure `local.properties` points to your Android SDK (`sdk.dir=...`).
3. Sync Gradle and run the `app` configuration on an emulator or device (API 26+).
4. **Command line:**
   ```powershell
   .\gradlew.bat assembleDebug
   ```
   The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
5. Optional override for the backend base URL at build time:
   ```powershell
   .\gradlew.bat assembleDebug -PSPOTIT_API_BASE_URL=http://10.0.2.2:4000/
   ```
   (You can also change the Server URL and Bearer token at runtime inside **Settings → Backup & Sync → Server URL**.)

---

## Backend Setup & API Documentation

The backend is strictly **optional**—all core SpotIt features work 100% offline.

```powershell
cd backend
npm install
Copy-Item .env.example .env
# Optional: set API_AUTH_TOKEN in .env to require Bearer auth on sync endpoints
npm start
```

### Endpoints

| Method | Path | Auth | Description |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public | Server liveness check (`{ status, timestamp }`) |
| `GET` | `/api/items` | Bearer* | List non-deleted synced items |
| `POST` | `/api/items/sync` | Bearer* | Sync local item batch, return `syncedIds`, `conflicts`, and newer `serverItems` |
| `GET` | `/api/locations` | Bearer* | List non-deleted synced locations |
| `POST` | `/api/locations` | Bearer* | Upsert hierarchical locations (rejects stale updates) |
| `POST` | `/api/backup` | Bearer* | Store a full JSON backup snapshot |
| `POST` | `/api/devices/register` | Bearer* | Register/refresh an Android FCM device token |

`*` Enforced whenever `API_AUTH_TOKEN` is non-empty in `backend/.env`.

### Sync Strategy
1. Room is always the source of truth; items and locations carry a `sync_status` (`SYNCED`, `PENDING_UPLOAD`, `PENDING_DELETE`, `CONFLICT`).
2. When connectivity returns (if the user enabled Cloud Backup & Sync), `SyncWorker` pushes pending **locations first**, then **items**.
3. If the server holds a newer `updated_at`, it returns that item inside `conflicts[]` and the client marks the local record `CONFLICT` instead of silently overwriting it.
4. Network errors preserve all local data untouched.
5. Note: Photos and voice note audio binaries stay privately on the device; only metadata paths are included in JSON sync payloads.

---

## Firebase Cloud Messaging (FCM) Setup

SpotIt integrates `SpotItFirebaseMessagingService` and registers notification channels (`spotit_reminders_channel`, `spotit_sync_channel`). Without `google-services.json`, the app compiles and runs cleanly with FCM reported as **Not configured** in Settings, while local WorkManager reminders continue to work fully.

To enable push notifications:
1. Create a Firebase project and add an Android app with package name `com.example.spotit`.
2. Download `google-services.json` and place it in `app/google-services.json` (git-ignored).
3. Add the Google Services Gradle plugin (`com.google.gms.google-services`) to `build.gradle.kts` / `app/build.gradle.kts`.
4. Rebuild; `BuildConfig.FIREBASE_CONFIGURED` automatically flips to `true`.
5. Run the backend and enable Cloud Sync in Settings to register the device FCM token via `POST /api/devices/register`.

---

## Running Tests

### Android Unit Tests
```powershell
.\gradlew.bat testDebugUnitTest
```
Covers:
- `LocationHierarchyUseCasesTest` (path building, cycle detection, depth-first tree ordering)
- `SearchItemsUseCaseTest` (full-text across name/description/tags/category/location/box, filters, sorting, suggestions)
- `QrAndValidationUseCasesTest` (opaque QR ID generation, validation, voice-note-only item validation, tag parsing)
- `ItemRepositoryImplTest` (file cleanup on delete, `PENDING_DELETE` soft-delete when sync enabled)
- `CategoryRepositoryImplTest` (blank/duplicate rejection, delete guard when referenced by items)
- `ReminderRepositoryImplTest` (WorkManager scheduling, complete/dismiss cancellation, reschedule)
- `SyncRepositoryImplTest` (offline safety, conflict flagging, safe remote pull-merge without overwriting pending local edits)
- `SearchViewModelTest` (`StateFlow` reactivity across sort, search submission, and history recording)

### Android Database & Compose UI Tests (requires connected emulator/device)
```powershell
.\gradlew.bat connectedDebugAndroidTest
```
Covers:
- `SpotItDatabaseTest` (in-memory Room insert, search, `SET_NULL` location delete, `CASCADE` voice-note delete)
- `SpotItComponentsUiTest` (`SpotItItemCard` rendering assertions)
- `SpotItNavigationAndEmptyStateUiTest` (`SpotItEmptyState` rendering and action click assertion)

### Express Backend Tests
```powershell
npm --prefix backend test
```
Covers health check, locations sync, items sync, timestamp conflict detection, request validation, GET endpoints, backup creation, 404 handling, and Bearer auth middleware (401/403/200).

---

<!-- ## Known Limitations

- **FCM push notifications** require adding your own Firebase project's `app/google-services.json` and applying the Google Services plugin (not bundled to avoid committing credentials).
- **Binary media sync**: Item photos and voice note audio files remain strictly in app-private internal storage and are not uploaded as multipart blobs to the optional Express server.
- **On-device instrumentation tests / screenshots**: No running emulator was attached during automated build verification; `connectedDebugAndroidTest` is ready to run once an AVD or device is connected.
- **Room migrations**: Version is `1` with `exportSchema = true` and `DatabaseMigrations.ALL_MIGRATIONS` wired without destructive fallback; add explicit `Migration(1, 2)` entries when changing schema in future versions. -->
