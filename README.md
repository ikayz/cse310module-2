# Overview

As a software engineer, I built this native Android rebuild of **BudgetNest** across two iterative milestones to deepen my practical mastery of modern Android development—starting with an offline-first Jetpack Compose and Room foundation, and then extending it with cloud database synchronization, user authentication, and real-time remote change notifications powered by Firebase.

**BudgetNest** is a personal finance management application for Android (`dev.ikayz.budgetnest`) designed to help users record income and expenses in Zambian Kwacha (ZMW), inspect their transaction history, monitor their available balance in real time, and securely sync their data to the cloud.

### Module 2 — Offline-First Native Android Foundation
Module 2 established the core native Android architecture using Jetpack Compose and Material 3, exact integer-based (`Long` ngwee) financial math, clean MVVM state management with `StateFlow`, manual dependency injection, and local SQLite persistence with Room and Kotlin Flows.

- [Software Demo Video (Module 2 — Offline-First Android App)](https://youtu.be/OHASRnFY1rA)

### Module 3 — Cloud Database, Authentication & Real-Time Sync (Extends Module 2)
Module 3 directly extends the Module 2 Room foundation by integrating **Firebase Cloud Firestore** and **Firebase Authentication** without replacing Room or breaking offline support:

- **Cloud Database & Related Collections:** Stores user profile metadata in `users/{uid}` and personal transactions in the related subcollection `users/{uid}/transactions/{cloudId}`, protected by strict owner-only [firestore.rules](firestore.rules).
- **Full Cloud CRUD + Non-Destructive Room Migration (`v1 -> v2`):** Inserts, updates, deletes, and queries persist locally in Room first (using a unique `cloudId` UUID added via `MIGRATION_1_2`) and synchronize automatically with Cloud Firestore.
- **User Authentication:** Adds an Email/Password Sign In and Create Account flow (`AuthScreen` + `AuthViewModel`) backed by Firebase Auth, with account isolation and clean local cache clearing on sign-out.
- **Real-Time Cloud Change Notifications:** Uses Firestore's `addSnapshotListener` to pull remote cloud inserts, edits, and deletions directly into Room in real time and surface live `"Cloud update: ..."` snackbar notifications in the app.

- [Software Demo Video (Module 3 — Cloud Database & Sync Extension)](https://youtu.be/g1Kn68QY0kg)

### How to Use the App
1. **Sign In / Create Account:** Launch BudgetNest and sign in with an existing account or create a new one using your email and password (6+ characters).
2. **Dashboard:** View your **Available Balance**, **Total Income**, **Total Expenses**, sync status (`Synced • <email>`), and the 5 most recent transactions. Tap **Add** to record a new entry, **View all** to open full history, tap any recent item to edit it, or tap the top-bar logout icon to sign out.
3. **Add / Edit Transaction:** Choose **Expense** or **Income**, enter an amount in ZMW, provide a title, select a category chip, pick a date using the calendar picker, and optionally add a note. Saving updates Room immediately and syncs to Cloud Firestore.
4. **Transaction History:** Switch to the **History** tab to browse all transactions chronologically, search by title, note, or category name, filter by **All**, **Income**, or **Expenses**, tap any row to edit, or delete with an **Undo** snackbar.
5. **Live Cloud Updates:** Editing, adding, or deleting a document under `users/{uid}/transactions` in Cloud Firestore immediately updates the app's UI and displays a live `"Cloud update: ..."` notification.

### Purpose
My purpose in building BudgetNest across these two stages was to design a maintainable, real-world personal finance app that combines fast offline-first Room persistence with secure, reactive cloud synchronization and user authentication—while keeping the architecture clean, testable, and free of unnecessary abstractions.

# Development Environment

- **IDE & Platform Tools:** Android Studio, Android SDK (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`), Pixel 9a Android Emulator (AVD), ADB, Firebase CLI (`firebase-tools`)
- **Build System & Runtime:** Gradle Wrapper `8.14.3`, Android Gradle Plugin `8.11.1`, Google Services Plugin `4.4.2`, Zulu OpenJDK `17.0.13` LTS, Git & GitHub
- **Programming Language:** Kotlin `2.1.21`
- **Libraries & Cloud Services:**
  - **UI:** Jetpack Compose (Compose BOM `2025.06.01`), Material 3, Material Icons Extended, Navigation Compose `2.9.0`
  - **Architecture & Concurrency:** AndroidX Lifecycle (`lifecycle-runtime-compose`, `lifecycle-viewmodel-compose` `2.9.1`), Kotlin Coroutines, `Flow` / `StateFlow` / `SharedFlow`, `kotlinx-coroutines-play-services` (`1.10.2`), Manual Dependency Injection (`AppContainer` + `BudgetNestApplication`)
  - **Local Persistence:** Room (`2.7.2`) with Kotlin Symbol Processing (KSP `2.1.21-2.0.1`), non-destructive `MIGRATION_1_2`, and exported SQLite schemas (`1.json`, `2.json`)
  - **Cloud Backend:** Firebase Android BoM (`33.16.0`), Firebase Authentication (`firebase-auth`), Cloud Firestore (`firebase-firestore`), and deployed Firestore Security Rules (`firestore.rules`)
  - **Testing:** JUnit 4, `kotlinx-coroutines-test`, AndroidX JUnit, and `room-testing` (45 JVM unit tests + instrumented Room DAO tests)

# Useful Websites

* [Android Developers – Jetpack Compose Documentation](https://developer.android.com/develop/ui/compose/documentation)
* [Android Developers – Save data in a local database using Room](https://developer.android.com/training/data-storage/room)
* [Android Developers – Guide to App Architecture](https://developer.android.com/topic/architecture)
* [Firebase Documentation – Cloud Firestore for Android](https://firebase.google.com/docs/firestore/quickstart#kotlin+ktx)
* [Firebase Documentation – Firebase Authentication for Android](https://firebase.google.com/docs/auth/android/password-auth)
* [Kotlin Documentation – Coroutines and Flow](https://kotlinlang.org/docs/flow.html)
* [Material Design 3 – Components for Compose](https://m3.material.io/develop/android/jetpack-compose)

# Future Work

* Complete remaining UI/UX polish items: form error/not-found states, maximum amount bounds, delete/undo race hardening, `BudgetNestTheme` semantic color `CompositionLocal`, keyboard `imePadding()`/`ImeAction.Next` improvements on entry forms, and Compose UI instrumented tests.
* Add an explicit offline sync queue (pending-sync flags / retry on reconnect) for edits and deletes made while completely offline.
* Add user-defined custom categories synced to Firestore (building on the existing stable `categoryId` design).
* Support selectable multi-currency formatting stored on `users/{uid}` (building on `CurrencyConfig` and `CurrencyFormatter`).
* Add monthly budget limits, spending summaries/charts, and recurring transactions.
