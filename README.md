# FinHelper 💰

![Kotlin](https://img.shields.io/badge/Kotlin_Multiplatform-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Supabase](https://img.shields.io/badge/Supabase-3ECF8E?style=for-the-badge&logo=supabase&logoColor=white)
![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Desktop JVM](https://img.shields.io/badge/Desktop_JVM-0078D6?style=for-the-badge&logo=windows&logoColor=white)
![Release](https://img.shields.io/github/v/release/lexnicholls19/FinHelper?style=for-the-badge&color=10B981)

**FinHelper** is a modern, cross-platform personal finance and investment tracking application built with **Kotlin Multiplatform** and **Compose Multiplatform** for **Android** and **Desktop (JVM)**.

It features real-time cloud synchronization, multi-account balancing, savings pockets, automated Android notification parsing, and dedicated CDT (*Certificado de Depósito a Término*) term deposit progress tracking with visual progress indicators.

---

## 📱 Screenshots

### Desktop (Windows / JVM)

| Dashboard | CDT Creation & Account View |
| :---: | :---: |
| <img src="docs/screenshots/desktop-dashboard.jpeg" width="420" alt="Desktop Dashboard" /> | <img src="docs/screenshots/desktop-cdt.jpeg" width="420" alt="Desktop CDT Modal" /> |

### Mobile (Android)

| Dashboard | Savings Pockets | Scheduled Payments |
| :---: | :---: | :---: |
| <img src="docs/screenshots/mobile-dashboard.jpeg" width="220" alt="Mobile Dashboard" /> | <img src="docs/screenshots/mobile-pocket.jpeg" width="220" alt="Mobile Savings Pockets" /> | <img src="docs/screenshots/mobile-payments.jpeg" width="220" alt="Mobile Scheduled Payments" /> |

---

## ✨ Features

- **📊 Comprehensive Financial Dashboard**:
  - Net balance calculation across all debit, credit, savings pockets, and active CDTs.
  - Monthly income vs. expense summary with category breakdowns and 6-month evolution charts.
- **🏦 Multi-Account & Savings Pockets**:
  - Manage multiple bank accounts (Debit, Credit Cards, Cash).
  - Track credit card utilization percentages and credit limits.
  - Create and manage targeted Savings Pockets attached to specific accounts.
- **📈 CDT / Fixed-Term Investment Progress Tracker**:
  - Track active term deposits (CDTs) with visual progress bars indicating maturity dates, interest rates, and total yield.
  - Easily redeem CDTs upon maturity and auto-transfer principal + yield to designated bank accounts.
- **📅 Scheduled Payments & Subscriptions**:
  - Automated recurring payment reminders (Monthly, Biweekly, One-time).
  - One-click payment marking that records the transaction and automatically advances the next due date.
- **📲 Android Automated Transaction Capture**:
  - **Notification Listener Service**: Automatically parses bank notifications (e.g., Bancolombia, Nequi, Nu, Lulo, Daviplata) and records expenses in real time.
  - **Quick Settings Tiles**: Instant 1-tap floating window dialogs to log expenses or income directly from the Android quick settings panel.
- **📄 Native Excel Export & Google Drive Backup**:
  - Generates OpenXML `.xlsx` spreadsheets in memory with formulas, custom colors, and category groupings.
  - Uploads exported budgets directly to Google Drive folders.
- **🎨 Responsive OLED Dark UI**:
  - Adaptive UI layout with a full desktop sidebar for widescreen environments and a bottom navigation bar for mobile.

---

## 📥 Download

Pre-built installers and APKs are available on the [**Releases**](https://github.com/lexnicholls19/FinHelper/releases) page:

- **Windows:** Download and run the latest `.msi` installer.
- **Android:** Download the latest `.apk` and allow installation from unknown sources if prompted.

---

## 🛠 Tech Stack

- **Core**: [Kotlin Multiplatform (KMP)](https://kotlinlang.org/docs/multiplatform.html)
- **UI Framework**: [Compose Multiplatform](https://www.jetbrains.com/lp/compose-multiplatform/) & Material 3 (Custom OLED dark theme)
- **Backend & Database**: [Supabase Kotlin SDK](https://github.com/supabase-community/supabase-kt) (Auth with Google PKCE, Postgrest Database, Realtime subscriptions)
- **Networking & Serialization**: [Ktor Client](https://ktor.io/) 3.0.3 & `kotlinx.serialization`
- **Android Integration**: NotificationListenerService, Quick Settings Tile Services, Google Play Services Auth
- **Desktop (JVM)**: Swing / Skiko windowing with custom frameless window control implementation

---

## 🚀 Getting Started

### Prerequisites

- **JDK 17** or higher
- **Android SDK** (API Level 34+) for Android builds
- **Gradle 8.x+** (included via wrapper)

### Configuration

1. **Supabase Setup**:
   - Create a project on [Supabase](https://supabase.com).
   - Run the initial database setup scripts for `transactions`, `accounts`, `scheduled_payments`, `account_pockets`, `cdts`, and `user_profiles`.
   - Update your credentials in `shared/src/commonMain/kotlin/com/lexnicholls/finhelper/SupabaseClient.kt`:
     ```kotlin
     val client = createSupabaseClient(
         supabaseUrl = "https://YOUR_SUPABASE_PROJECT_ID.supabase.co",
         supabaseKey = "YOUR_SUPABASE_ANON_KEY"
     )
     ```

2. **Google Authentication & Deep Linking**:
   - Configure Google Sign-In in Supabase Auth using the deep link scheme: `com.lexnicholls.finhelper://login`.

---

## 📦 Building & Running

### Android App

```bash
# Build Debug APK
./gradlew :androidApp:assembleDebug

# Build Release APK
./gradlew :androidApp:assembleRelease
```

### Desktop App (JVM)

```bash
# Run Desktop Application
./gradlew :desktopApp:run
```

### Packaging Desktop Executables & Installers

Compose Multiplatform includes native distribution tasks for desktop installers:

```bash
# Package for your current operating system
./gradlew :desktopApp:packageDistributionForCurrentOS

# Build Windows Installer (.msi)
./gradlew :desktopApp:packageMsi

# Build macOS Installer (.dmg)
./gradlew :desktopApp:packageDmg

# Build Linux Package (.deb)
./gradlew :desktopApp:packageDeb
```
*Generated installers will be located in `desktopApp/build/compose/binaries/main/`.*

---

## 🗺 Roadmap

- [ ] **Multi-Currency Support**: Automatic live currency exchange rate conversions.
- [ ] **iOS Platform Support**: Expand Compose Multiplatform targets to iOS (`iosApp`).
- [ ] **Custom Notification Parsing Rules**: UI screen to define custom regex patterns for any bank notification.
- [ ] **Advanced Analytics**: Interactive financial charts (Pie & Line graphs) for monthly trends and savings ratios.
- [ ] **Offline-First Mode**: Local SQLite / Room persistence layer with background Supabase sync queue.

---

## 📄 License

Distributed under the MIT License. See `LICENSE` for more information.# FinHelper 💰

![Kotlin](https://img.shields.io/badge/Kotlin_Multiplatform-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Supabase](https://img.shields.io/badge/Supabase-3ECF8E?style=for-the-badge&logo=supabase&logoColor=white)
![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Desktop JVM](https://img.shields.io/badge/Desktop_JVM-0078D6?style=for-the-badge&logo=windows&logoColor=white)
![Release](https://img.shields.io/github/v/release/lexnicholls19/FinHelper?style=for-the-badge&color=10B981)

**FinHelper** is a modern, cross-platform personal finance and investment tracking application built with **Kotlin Multiplatform** and **Compose Multiplatform** for **Android** and **Desktop (JVM)**.

It features real-time cloud synchronization, multi-account balancing, savings pockets, automated Android notification parsing, and dedicated CDT (*Certificado de Depósito a Término*) term deposit progress tracking with visual progress indicators.

---

## 📱 Screenshots

### Desktop (Windows / JVM)

| Dashboard | CDT Creation & Account View |
| :---: | :---: |
| <img src="docs/screenshots/desktop-dashboard.jpeg" width="420" alt="Desktop Dashboard" /> | <img src="docs/screenshots/desktop-cdt.jpeg" width="420" alt="Desktop CDT Modal" /> |

### Mobile (Android)

| Dashboard | Savings Pockets | Scheduled Payments |
| :---: | :---: | :---: |
| <img src="docs/screenshots/mobile-dashboard.jpeg" width="220" alt="Mobile Dashboard" /> | <img src="docs/screenshots/mobile-pocket.jpeg" width="220" alt="Mobile Savings Pockets" /> | <img src="docs/screenshots/mobile-payments.jpeg" width="220" alt="Mobile Scheduled Payments" /> |

---

## ✨ Features

- **📊 Comprehensive Financial Dashboard**:
  - Net balance calculation across all debit, credit, savings pockets, and active CDTs.
  - Monthly income vs. expense summary with category breakdowns and 6-month evolution charts.
- **🏦 Multi-Account & Savings Pockets**:
  - Manage multiple bank accounts (Debit, Credit Cards, Cash).
  - Track credit card utilization percentages and credit limits.
  - Create and manage targeted Savings Pockets attached to specific accounts.
- **📈 CDT / Fixed-Term Investment Progress Tracker**:
  - Track active term deposits (CDTs) with visual progress bars indicating maturity dates, interest rates, and total yield.
  - Easily redeem CDTs upon maturity and auto-transfer principal + yield to designated bank accounts.
- **📅 Scheduled Payments & Subscriptions**:
  - Automated recurring payment reminders (Monthly, Biweekly, One-time).
  - One-click payment marking that records the transaction and automatically advances the next due date.
- **📲 Android Automated Transaction Capture**:
  - **Notification Listener Service**: Automatically parses bank notifications (e.g., Bancolombia, Nequi, Nu, Lulo, Daviplata) and records expenses in real time.
  - **Quick Settings Tiles**: Instant 1-tap floating window dialogs to log expenses or income directly from the Android quick settings panel.
- **📄 Native Excel Export & Google Drive Backup**:
  - Generates OpenXML `.xlsx` spreadsheets in memory with formulas, custom colors, and category groupings.
  - Uploads exported budgets directly to Google Drive folders.
- **🎨 Responsive OLED Dark UI**:
  - Adaptive UI layout with a full desktop sidebar for widescreen environments and a bottom navigation bar for mobile.

---

## 📥 Download

Pre-built installers and APKs are available on the [**Releases**](https://github.com/lexnicholls19/FinHelper/releases) page:

- **Windows:** Download and run the latest `.msi` installer.
- **Android:** Download the latest `.apk` and allow installation from unknown sources if prompted.

---

## 🛠 Tech Stack

- **Core**: [Kotlin Multiplatform (KMP)](https://kotlinlang.org/docs/multiplatform.html)
- **UI Framework**: [Compose Multiplatform](https://www.jetbrains.com/lp/compose-multiplatform/) & Material 3 (Custom OLED dark theme)
- **Backend & Database**: [Supabase Kotlin SDK](https://github.com/supabase-community/supabase-kt) (Auth with Google PKCE, Postgrest Database, Realtime subscriptions)
- **Networking & Serialization**: [Ktor Client](https://ktor.io/) 3.0.3 & `kotlinx.serialization`
- **Android Integration**: NotificationListenerService, Quick Settings Tile Services, Google Play Services Auth
- **Desktop (JVM)**: Swing / Skiko windowing with custom frameless window control implementation

---

## 🚀 Getting Started

### Prerequisites

- **JDK 17** or higher
- **Android SDK** (API Level 34+) for Android builds
- **Gradle 8.x+** (included via wrapper)

### Configuration

1. **Supabase Setup**:
   - Create a project on [Supabase](https://supabase.com).
   - Run the initial database setup scripts for `transactions`, `accounts`, `scheduled_payments`, `account_pockets`, `cdts`, and `user_profiles`.
   - Update your credentials in `shared/src/commonMain/kotlin/com/lexnicholls/finhelper/SupabaseClient.kt`:
     ```kotlin
     val client = createSupabaseClient(
         supabaseUrl = "https://YOUR_SUPABASE_PROJECT_ID.supabase.co",
         supabaseKey = "YOUR_SUPABASE_ANON_KEY"
     )
     ```

2. **Google Authentication & Deep Linking**:
   - Configure Google Sign-In in Supabase Auth using the deep link scheme: `com.lexnicholls.finhelper://login`.

---

## 📦 Building & Running

### Android App

```bash
# Build Debug APK
./gradlew :androidApp:assembleDebug

# Build Release APK
./gradlew :androidApp:assembleRelease
```

### Desktop App (JVM)

```bash
# Run Desktop Application
./gradlew :desktopApp:run
```

### Packaging Desktop Executables & Installers

Compose Multiplatform includes native distribution tasks for desktop installers:

```bash
# Package for your current operating system
./gradlew :desktopApp:packageDistributionForCurrentOS

# Build Windows Installer (.msi)
./gradlew :desktopApp:packageMsi

# Build macOS Installer (.dmg)
./gradlew :desktopApp:packageDmg

# Build Linux Package (.deb)
./gradlew :desktopApp:packageDeb
```
*Generated installers will be located in `desktopApp/build/compose/binaries/main/`.*

---

## 🗺 Roadmap

- [ ] **Multi-Currency Support**: Automatic live currency exchange rate conversions.
- [ ] **iOS Platform Support**: Expand Compose Multiplatform targets to iOS (`iosApp`).
- [ ] **Custom Notification Parsing Rules**: UI screen to define custom regex patterns for any bank notification.
- [ ] **Advanced Analytics**: Interactive financial charts (Pie & Line graphs) for monthly trends and savings ratios.
- [ ] **Offline-First Mode**: Local SQLite / Room persistence layer with background Supabase sync queue.

---

## 📄 License

Distributed under the MIT License. See `LICENSE` for more information.

---

## ❤️ Credits

FinHelper is a project focused on financial clarity and smarter personal money management, developed with love by [Lex Nicholls](https://github.com/lexnicholls19).
