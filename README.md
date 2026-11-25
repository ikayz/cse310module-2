# Overview

As a software engineer, I built this native Android rebuild of **BudgetNest** to deepen my practical mastery of modern Android development—specifically declarative UI design with Jetpack Compose and Material 3, reactive local persistence with Room and Kotlin Flows, clean MVVM state management with `StateFlow`, manual dependency injection, and disciplined automated testing.

**BudgetNest** is an offline-first personal finance management application for Android designed to help users record income and expenses in Zambian Kwacha (ZMW), inspect their transaction history, and monitor their available balance in real time.

### How to Use the App
1. **Dashboard:** Open the app to view your **Available Balance**, **Total Income**, **Total Expenses**, and the 5 most recent transactions. Tap **Add** (the floating action button) to record a new entry, tap **View all** to open the full history, or tap any recent transaction to edit it.
2. **Add / Edit Transaction:** Choose **Expense** or **Income**, enter an amount in ZMW, provide a title, select a category chip, pick a transaction date using the calendar picker, and optionally add a note. Tap **Save Transaction** (or **Update Transaction**) to persist the record locally—balances update immediately.
3. **Transaction History:** Switch to the **History** tab to browse all transactions chronologically. Use the search bar to search by title, note, or category name, tap the **All**, **Income**, or **Expenses** filter chips to narrow results, tap any row to edit it, or tap the delete icon to remove a transaction with an **Undo** snackbar option.

### Purpose
My purpose in rebuilding BudgetNest from scratch was to create a fast, reliable, offline-first personal finance tool with accurate integer-based (ngwee) financial calculations, while applying clean separation of concerns between the UI, presentation logic, and SQLite data layer without unnecessary architectural complexity.

[Software Demo Video](https://youtu.be/OHASRnFY1rA)

# Development Environment

- **IDE & Platform Tools:** Android Studio, Android SDK (`compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`), Pixel 9a Android Emulator (AVD), ADB
- **Build System & Runtime:** Gradle Wrapper `8.14.3`, Android Gradle Plugin `8.11.1`, Zulu OpenJDK `17.0.13` LTS, Git & GitHub
- **Programming Language:** Kotlin `2.1.21`
- **Libraries & Frameworks:**
  - **UI:** Jetpack Compose (Compose BOM `2025.06.01`), Material 3, Material Icons Extended, Navigation Compose `2.9.0`
  - **Architecture & Concurrency:** AndroidX Lifecycle (`lifecycle-runtime-compose`, `lifecycle-viewmodel-compose` `2.9.1`), Kotlin Coroutines & `Flow` / `StateFlow` (`1.10.2`), Manual Dependency Injection (`AppContainer` + `BudgetNestApplication`)
  - **Local Persistence:** Room (`2.7.2`) with Kotlin Symbol Processing (KSP `2.1.21-2.0.1`) and exported SQLite schemas
  - **Testing:** JUnit 4, `kotlinx-coroutines-test`, AndroidX JUnit, and `room-testing` (in-memory SQLite instrumented tests)

# Useful Websites

* [Android Developers – Jetpack Compose Documentation](https://developer.android.com/develop/ui/compose/documentation)
* [Android Developers – Save data in a local database using Room](https://developer.android.com/training/data-storage/room)
* [Android Developers – Guide to App Architecture](https://developer.android.com/topic/architecture)
* [Kotlin Documentation – Coroutines and Flow](https://kotlinlang.org/docs/flow.html)
* [Material Design 3 – Components for Compose](https://m3.material.io/develop/android/jetpack-compose)

# Future Work

* Complete remaining Phase 4 quality improvements: form error/not-found handling, maximum amount bounds, delete/undo race hardening, `BudgetNestTheme` semantic color `CompositionLocal`, keyboard `imePadding()`/`ImeAction.Next` ergonomics, and Compose UI instrumented tests.
* Add user-defined custom categories backed by a Room `categories` table (building on the existing stable `categoryId` design).
* Support selectable multi-currency formatting in app settings (building on `CurrencyConfig` and `CurrencyFormatter`).
* Add monthly budget limits, spending summaries/charts, and recurring transactions.
* Introduce optional cloud synchronization and user authentication in a future release.
* Add Cloud Sync with Firebase
