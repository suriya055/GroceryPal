# GroceryPal — Android Grocery Shopping Manager & Calculation Engine

GroceryPal is a production-grade, offline-first Android application designed to plan, track, and optimize grocery shopping with a mathematically precise calculation engine.

---

## 1. Architecture Overview

GroceryPal is structured using **Clean Architecture + MVVM** with strict layer separation:

```
GroceryPal/
├── core-engine/                   # Pure Kotlin Domain Module (Zero Android dependencies)
│   └── src/
│       ├── main/kotlin/com/grocerypal/core/engine/
│       │   ├── calculator/        # GroceryCalculationEngine (Deterministic math)
│       │   ├── converter/         # UnitConverter (g/kg/oz/lb, ml/L/fl oz/gal)
│       │   └── model/             # Money (BigDecimal), Units, Taxes, Discounts, Summaries
│       └── test/kotlin/           # 100% test suite for mathematical accuracy
│
├── app/                           # Android Application Module
│   └── src/main/java/com/grocerypal/
│       ├── data/                  # Room DB (Entities, DAOs, Database, Repositories)
│       ├── domain/                # Use-cases & domain interfaces
│       ├── di/                    # Hilt Dependency Injection Modules
│       └── ui/                    # Jetpack Compose UI (Material 3)
│           ├── home/              # Multiple lists, creation, duplicate, archive, progress
│           ├── listdetail/        # Active vs. Checked items, sticky totals bar, store mode
│           ├── addedititem/       # History autocomplete, live calculation preview
│           ├── common/            # Empty states, shared UI components
│           ├── navigation/        # Type-safe Navigation Compose routes
│           └── theme/             # Fresh Green Material 3 dynamic color scheme
```

### Key Engineering Guarantees
1. **Zero Floating-Point Drift**: All monetary calculations use `BigDecimal` with explicit scale and `RoundingMode.HALF_UP`.
2. **Offline-First**: Room database is the single source of truth. All data survives app restarts, process death, and configuration changes.
3. **Missing Price Isolation**: Items without user-entered prices are strictly tracked and counted separately—never silently coerced to zero.
4. **Deterministic Bill Splitting**: Total cents/paise are divided evenly, and any remaining minor units are deterministically distributed one cent each to the first $R$ participants so the sum strictly matches the grand total.
5. **Exact Budget Alerts**: Flags lists at exactly 80.00% (`WARNING_80`) and 100.00% (`EXCEEDED_100`).

---

## 2. Prerequisites
- **JDK**: Java 21 (bundled JetBrains Runtime or standard OpenJDK 21)
- **Android SDK**: Compile SDK 35, Min SDK 26, Target SDK 35
- **Gradle**: 8.9 (via included `./gradlew` wrapper)
- **Android Gradle Plugin (AGP)**: 8.7.2
- **Kotlin**: 2.0.20 (with Compose Compiler 2.0.20)

---

## 3. Build & Test Instructions

### Run Core Engine Unit Tests
```bash
./gradlew :core-engine:test
```

### Build Debug APK
```bash
./gradlew :app:assembleDebug
```
The output APK is generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 4. Verification Checklist (MVP Phase)

- [x] **Project Structure & Dependency Catalog**: Version catalog in `gradle/libs.versions.toml` with verified artifacts.
- [x] **Pure Kotlin Calculation Engine**: Independent JVM module with `BigDecimal` arithmetic, `Money` value object, and `RoundingMode.HALF_UP`.
- [x] **Core Engine Test Suite**:
  - Line totals with decimal quantities (e.g. 1.375 kg @ $4.80/kg = $6.60)
  - Percentage discounts (e.g. 15% off $20.00 = $3.00 off, net $17.00)
  - Fixed discounts (e.g. $2.50 off $10.00 = $7.50 net)
  - Tax-exclusive ($10 + 8% = $10.80) vs. Tax-inclusive ($10.80 with 8% embedded = $10 net + $0.80 tax)
  - Buy-2-Get-1 Free & "3 for fixed price" bundle offers
  - Unit conversions round-trips (kg <-> g, lb <-> g)
  - Bill splitting remainder penny allocation (e.g. $10.00 / 3 -> $3.34, $3.33, $3.33 = $10.00)
  - Budget thresholds at exactly 80.00% and 100.00%
  - Isolated missing price detection
- [x] **Room Local Persistence**:
  - `ShoppingListEntity`, `ListItemEntity`, `CategoryEntity`
  - Money stored as integer minor units (`Long`) and quantities as `BigDecimal` strings
  - Pre-populated starter categories clearly labeled as `SAMPLE DATA`
- [x] **Jetpack Compose UI (Material 3)**:
  - Fresh Green palette (`#2E7D32`), light/dark and dynamic theme support
  - Multiple lists management (Active vs. Archived tabs, create, duplicate, rename, delete)
  - List detail screen with checked items automatically moved to bottom
  - Sticky bottom totals bar updating in real time
  - Add/Edit item screen with live calculation preview and purchase history autocomplete
  - Full TalkBack accessibility and minimum 48dp touch targets

---

## 5. Xiaomi / MIUI / HyperOS Device Optimization for Reminders

Xiaomi devices running MIUI or HyperOS enforce aggressive background process limits that can terminate `WorkManager` background workers and suppress scheduled notifications if battery saver policies are left on defaults.

To guarantee that daily expiry reminders trigger reliably:

1. **Enable Autostart**:
   - Go to **Settings > Apps > Manage Apps > GroceryPal**.
   - Toggle **Autostart** (or *Allow background auto-start*) to **ON**.
2. **Disable MIUI Battery Saver**:
   - In the same app info menu, scroll to **Battery Saver**.
   - Change selection from *"MIUI Battery Saver (recommended)"* to **"No restrictions"**.
3. **Lock App in Recent Tasks**:
   - Open GroceryPal and swipe up to the **Recent Apps** screen.
   - Long-press (or drag down) on the GroceryPal card and tap the **Lock Icon** (🔒). This prevents the MIUI cleaner from purging the app process.
4. **Notification Channel Importance (Android 13+)**:
   - Ensure the notification channel `grocerypal_expiry_channel` is allowed with banner/pop-up privileges in **Settings > Notifications**.

---

## 6. Release Build & Cryptographic Signing

GroceryPal uses R8 code shrinking and resource optimization in `release` builds (`isMinifyEnabled = true`), guarded by strict ProGuard keep rules in `app/proguard-rules.pro` for Room entities, Hilt ViewModels, Compose, ML Kit, and WorkManager.

> [!NOTE]
> **Release APK Signing Configuration**: In this repository, `app/build.gradle.kts` sets `release { signingConfig = signingConfigs.getByName("debug") }`. This allows release-minified (R8) builds to be assembled (`./gradlew :app:assembleRelease`) and installed directly onto physical hardware via `adb install` or Android package installer for real-device testing without requiring custom developer certificates. For production distribution (Google Play Store, F-Droid), override the release signing config as shown below.

### Generating a Production Keystore
Generate a private release keystore using the standard JDK `keytool` utility (never commit `.keystore` or `.jks` files to version control):
```bash
keytool -genkeypair -v \
  -keystore grocerypal-release.jks \
  -alias grocerypal-key \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -storetype PKCS12
```

### Configuring Production Signing via Environment Variables
To sign production APKs or Android App Bundles without hardcoding secrets:

1. Store the credentials outside git (e.g. in your secure local `~/.gradle/gradle.properties` or CI/CD secrets):
   ```properties
   GROCERYPAL_KEYSTORE_PATH=/path/to/grocerypal-release.jks
   GROCERYPAL_KEYSTORE_PASSWORD=your_secure_keystore_password
   GROCERYPAL_KEY_ALIAS=grocerypal-key
   GROCERYPAL_KEY_PASSWORD=your_secure_key_password
   ```

2. Assemble the production release APK:
   ```bash
   ./gradlew :app:assembleRelease
   ```
   Or assemble an Android App Bundle (AAB) for Google Play:
   ```bash
   ./gradlew :app:bundleRelease
   ```

### Backup Rationale (`android:allowBackup="false"`) & Plain JSON Format
`android:allowBackup` is deliberately configured to `false` in `AndroidManifest.xml`.
GroceryPal is a privacy-first, offline financial and inventory management tool. Automatic Android cloud backups across arbitrary cloud endpoints risk leaking private household spending, budget constraints, and custom item history. Instead, GroceryPal provides an in-app, user-controlled, deterministic JSON export and import facility with schema version validation and corrupted file rejection.

**Security Notice on Backups**:
Backup files exported by GroceryPal are **plain, unencrypted JSON text files**. They contain your lists, pantry inventory, recipes, trip history, and user settings in standard readable JSON without encryption. Users are advised to store and transfer exported backup files securely.

---

## 8. Barcode Storage Architecture & Limitations
Product barcodes captured via CameraX / ML Kit or manually entered are stored inside the `notes` column of `ListItemEntity` with the prefix `"Barcode: <code>"`.

- **Verification Status: Built, untested**: Camera preview and ML Kit analyzer pipeline are implemented in `BarcodeScannerDialog.kt`. However, real camera barcode decoding with a physical or on-screen barcode decoded and proven via logcat remains **Built, untested** (no automated robot arm or physical test harness was present to hold barcodes before the hardware lens). Manual barcode entry fallback and note-based association are verified.
- **Zero Schema Mutation**: By storing in `notes`, the Room database schema remains at version 4, ensuring full stability and backwards compatibility across updates.
- **Architectural Limitations**:
  1. **Substring Match Risk**: Local lookup utilizes `notes LIKE '%' || :code || '%'`. If a note contains coincident numbers, a partial match could occur.
  2. **Unindexed Table Scan**: Because `notes` is an unindexed free-form text column, barcode lookups perform a full table scan rather than an indexed lookup.
  3. **Note Deletion Fragility**: If a user clears the notes text field, the barcode association for that item is removed.

---

## 9. Plain-Language Privacy Statement & Verified Manifest Disclosures

**GroceryPal is built on a strict privacy-first model with full architectural transparency:**

1. **Manifest Permissions (Verified via `aapt dump permissions app-release.apk`)**:
   - `android.permission.CAMERA`: Required for camera preview in the on-device barcode scanner.
   - `android.permission.RECORD_AUDIO`: Required for microphone input in Voice Quick-Add.
   - `android.permission.POST_NOTIFICATIONS`: Required on Android 13+ for local scheduled pantry expiry reminders.
   - `android.permission.INTERNET`: **Merged transitively** into the release APK manifest by Google ML Kit's internal transport dependency (`com.google.android.datatransport:transport-backend-cct:2.3.3`). GroceryPal's own application code contains zero networking code, zero HTTP clients, zero analytics SDKs, and zero cloud backend servers.
   - `android.permission.ACCESS_NETWORK_STATE`: Merged transitively by AndroidX WorkManager and DataTransport.
   - `android.permission.WAKE_LOCK` & `RECEIVE_BOOT_COMPLETED`: Used by AndroidX WorkManager to reschedule local pantry expiry checks across device reboots.
   - `android.permission.FOREGROUND_SERVICE`: Used by AndroidX WorkManager for prolonged background jobs if required.
2. **Bundled Vision Model**: Barcode scanning utilizes the **bundled** artifact `com.google.mlkit:barcode-scanning:17.3.0`. The machine vision model (`libbarhopper_v3.so`) is packaged directly inside the APK; it does not download vision models dynamically from Google Play Services.
3. **Speech Recognition Service Disclosure**: Voice Quick-Add interfaces with Android's system `SpeechRecognizer` API. GroceryPal itself neither records nor stores audio files. However, users should note that the device's selected OS speech recognition service (such as Google Speech Services) may process or transmit audio to its speech recognition servers depending on the device's system settings.
4. **Zero Third-Party Trackers**: No analytics SDKs, crash trackers, ad frameworks, or fingerprinting libraries are included in the source code.
5. **Local On-Device Storage**: All shopping lists, item prices, trip histories, pantry stocks, recipes, and preferences are stored exclusively on the device in a sandboxed SQLite database (`grocerypal.db`) managed by Android Room.
6. **Local Export & Backup**: Backup files (plain JSON) and spending reports (CSV) are written only when the user explicitly triggers an export via Android's system document picker (`ACTION_CREATE_DOCUMENT`).

---

## 10. Startup Performance & Splash Screen Architecture

- **Cold-Start Time (Measured via `adb shell am start -W -n com.grocerypal/.MainActivity` on Redmi 7A, Android 14)**:
  - `LaunchState: COLD`
  - `TotalTime: 5,305 ms` (5.3s on Snapdragon 439 debug build)
  - `WaitTime: 5,318 ms`
- **In-App Splash Duration**: 800 ms minimum (`delay(800L)` to eliminate visual flicker), immediately skippable via tap, preserved across configuration changes via `rememberSaveable` so it is not re-triggered upon device rotation.
- **Handoff Architecture**: System splash (`Theme.App.Starting`) uses background `#FFF5FAF4` (matching in-app splash top-center color) and a dedicated `@drawable/ic_splash_mascot` (576x576 RGBA canvas with crisp 192dp safe-circle mascot), eliminating both background color flash and icon scaling jumps.
- **Source Asset Resolution & Upstream Request Note**:
  - The current source splash asset (`in_app_splash.webp`) is 572x1024 px.
  - Per project requirements, no artificial blurring or fake AI/bicubic upscaling has been applied to this asset.
  - **Action Item for Design Team**: Please provide an official **1440x2560** high-resolution PNG/WebP export of the splash screen artwork for production QHD+ rendering.
- **Splash Screen Multi-Window Verification Captures**:
  - `docs/screenshots/splash_9_18.png`: 720x1440 (9:18 standard mobile). `ContentScale.Crop` fills display with 10.74% side margins protecting title and tagline.
  - `docs/screenshots/splash_tablet_3_4.png`: 1080x1440 (3:4 tablet). `ContentScale.Fit` centers artwork; sampled vertical gradient (#F5FAF4 to #DAF8E7) fills side pillars seamlessly without vertical clipping.
  - `docs/screenshots/splash_tall_9_20.png`: 720x1600 (9:20 tall mobile). `ContentScale.Crop` fills display with 6.38% side margins protecting title text.

---

## 11. Navigation Route Mapping & Action Accessibility

Following the top app bar header simplification (Home top bar capped to Logo, Title, and Search), every secondary and utility action previously accessible via Home is mapped to standard bottom navigation and the dedicated `More` destination:

| Action / Destination | Prior Location (Home Header) | Current Verified Location |
|----------------------|------------------------------|---------------------------|
| **Settings & Preferences** | Gear icon | `More` tab -> `Settings & Preferences` |
| **Backup and Export** | 3-dot overflow menu | `More` tab -> `Backup & Export` |
| **Compare Product Prices** | 3-dot overflow menu | `More` tab -> `Compare Product Prices` & List Detail overflow |
| **Change Calculator** | Standalone tool | `More` tab -> `Change Calculator` & List Detail overflow |
| **About GroceryPal** | Sub-navigation | `More` tab -> `About GroceryPal` |
| **Privacy Statement** | Sub-navigation | `More` tab -> `Privacy Statement` |
| **Pantry & Inventory** | 3-dot overflow menu | Bottom Navigation Bar -> `Pantry` tab |
| **Recipes & Meal Plans** | 3-dot overflow menu | Bottom Navigation Bar -> `Meals` tab |
| **Spending Insights** | 3-dot overflow menu | Bottom Navigation Bar -> `Insights` tab |

---

## 12. Soft Green Theme & WCAG AA Contrast Audit

The app's brand palette is directly sampled from the mascot and logo artwork, with dynamic color turned off by default (`dynamicColor = false` in `Theme.kt`) to ensure the fresh soft green identity remains consistent across all Android 12+ devices.

### Measured Contrast Ratios (Target: WCAG AA $\ge$ 4.5:1)

| UI Element Pair | Foreground Color | Background Color | Contrast Ratio | WCAG AA Status |
|-----------------|------------------|------------------|----------------|----------------|
| **Body text on Light Background** | `#191C19` (Charcoal) | `#F4F5EF` (Brand Background) | **15.68 : 1** | PASS ($\ge$ 4.5:1) |
| **Title text on Light Background** | `#143818` (Deep Forest) | `#F4F5EF` (Brand Background) | **11.91 : 1** | PASS ($\ge$ 4.5:1) |
| **Card text on Surface** | `#191C19` (Charcoal) | `#FFFFFF` (Surface Card) | **17.19 : 1** | PASS ($\ge$ 4.5:1) |
| **Card text on Surface Tint** | `#191C19` (Charcoal) | `#D0E7CB` (Primary Container) | **13.08 : 1** | PASS ($\ge$ 4.5:1) |
| **Primary Button label** | `#0D2E0F` (On-Primary) | `#67B057` (Brand Primary) | **5.60 : 1** | PASS ($\ge$ 4.5:1) |
| **Dark Mode Body text** | `#E2E6DF` (On-Background) | `#121512` (Dark Background) | **14.56 : 1** | PASS ($\ge$ 4.5:1) |
| **Dark Mode Sage Primary** | `#8EBF80` (Sage Primary) | `#121512` (Dark Background) | **8.68 : 1** | PASS ($\ge$ 4.5:1) |
| **Dark Mode Button label** | `#072409` (On-Primary) | `#8EBF80` (Sage Primary) | **7.41 : 1** | PASS ($\ge$ 4.5:1) |

> [!NOTE]
> White (`#FFFFFF`) on `#67B057` yields only 2.65:1 (failing WCAG AA normal text). Consequently, GroceryPal binds `onPrimary` to `#0D2E0F` (deep forest green extracted from artwork shadows), achieving a compliant **5.60:1** contrast ratio.




