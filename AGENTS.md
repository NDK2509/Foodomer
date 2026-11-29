# AGENTS.md — Foodomer

## Product Overview

**Foodomer** (`com.example.foodomer`) is an Android application built with Kotlin and Jetpack Compose that helps users decide what and where to eat.

Core purpose:
- **Add foods and food/restaurant details**: Organize meals and restaurant options by category with name, price, image, and description.
- **Randomize meal & restaurant choices**: Spin/randomize food or restaurant picks for **breakfast**, **lunch**, or **dinner**, and review past selections in history.
- **Share via QR code scan**: Share saved foods/recommendations with others by generating and scanning QR codes.

---

## Feature Status

### Implemented
- **Home & Browsing** (`HomeScreen`, `HomeViewModel`): Browse categories and food items, with quick actions to create categories or foods.
- **Create Category & Create Food** (`CreateCategoryScreen`, `CreateFoodScreen`, `CreateCategoryViewModel`, `CreateFoodViewModel`): Add categories and foods with name, price, category, image, and description.
- **Food Details** (`FoodDetailsScreen`, `FoodDetailsViewModel`): View detailed information for a selected food item and delete/manage it.
- **Randomizer** (`RandomizerScreen`, `RandomizerViewModel`): Randomly pick a food/restaurant option and record picks.
- **Randomization History** (`RandomHistoryScreen`, `RandomHistoryViewModel`): View previously randomized food selections.
- **Welcome Onboarding** (`WelcomeScreen`): Welcome screen composable.

### Planned / Roadmap
- **QR Code Sharing & Scanning**: Generate QR codes to share food/restaurant entries and scan QR codes to import shared items (`icon_qr_code_scanner.xml` and `icon_share.xml` drawable assets are already included in `app/src/main/res/drawable/`).
- **Search & Settings**: `Destinations.Search` and `Destinations.Settings` are declared in `Destinations.kt` and are not yet wired into `MainNavigation.kt`.

---

## Tech Stack & Build Commands

- **Language & Toolchain**: Kotlin `2.3.21` (with Compose Compiler plugin `org.jetbrains.kotlin.plugin.compose`), KSP `2.3.14`, Android Gradle Plugin `8.13.2`, Gradle `8.14.8`, Java `17`
- **Android SDK**: `compileSdk 36`, `minSdk 27`, `targetSdk 36`
- **UI & Navigation**: Jetpack Compose BOM `2026.06.01` (`material`, `material-icons-core`, `ui`), Navigation Compose `2.9.8`, Core KTX `1.18.0`, Activity Compose `1.13.0`, Coil Compose `2.7.0`
- **Architecture & Persistence**: Lifecycle/ViewModel Compose `2.10.0`, Room `2.8.5` (with KSP)

Common verification commands (run from repository root):
```bash
bash ./gradlew assembleDebug
bash ./gradlew testDebugUnitTest
```

---

## Architecture & Key Packages

All source code lives under `app/src/main/java/com/example/foodomer/`:

- **Dependency Injection & App Entry**:
  - `MainApplication.kt` & `AppContainer.kt` (`IAppContainer` / `AppContainer`): Manual DI container providing lazy `FoodRepository`, `CategoryRepository`, and `HistoryRepository`.
  - `ui/AppViewModelProvider.kt`: Central ViewModel factory wiring repositories into ViewModels.
  - `MainActivity.kt`: Single-activity Compose host.
- **Database (`database/`)**:
  - `AppDatabase.kt`: Room database `"FoodomerDB"` (version `1`, `exportSchema = false`).
  - `entities/`:
    - `Category` (`categories` table): `id`, `name`, `description`, `is_deleted` soft-delete flag, timestamps.
    - `Food` (`foods` table): `id`, `category_id` (FK to `categories` with `CASCADE`), `name`, `price`, `img`, `description`, `is_deleted` soft-delete flag, timestamps; plus `FoodWithCategory`.
    - `History` (`history` table): `id`, `food_id` (FK to `foods` with `CASCADE`), `created_at`; plus `HistoryWithFood`.
  - `daos/` (`BaseDAO`, `CategoryDAO`, `FoodDAO`, `HistoryDAO`) and `repositories/` (`CategoryRepository`, `FoodRepository`, `HistoryRepository`).
- **Navigation (`navigation/`)**:
  - `Destinations.kt`: Route definitions (`Welcome`, `Home`, `Randomizer`, `CreateCategory`, `CreateFood`, `FoodDetails/{id}`, `History`, `Settings`, `Search`).
  - `MainNavigation.kt`: `Scaffold` with `BottomBar` (tabs: `Home`, `Randomizer`, `History`) and `NavHost` (`startDestination = Destinations.Home.route`).
- **UI & Utilities (`ui/`, `utils/`)**:
  - `ui/screens/`: Screen-level composables.
  - `ui/components/core/` and feature subdirectories (`createcategory/`, `createfood/`, `home/`, `randomhistory/`, `randomizer/`, `welcome/`).
  - `ui/viewmodels/`: Screen ViewModels.
  - `ui/theme/`: `Color.kt`, `Constants.kt`, `Shape.kt`, `Theme.kt`, `Type.kt`.
  - `utils/`: `AnimationUtils.kt`, `DateUtils.kt`, `FileUtils.kt`, `NumberUtils.kt`, `ScreenUtils.kt`, `ShadowUtils.kt`, `StringUtils.kt`.

---

## Engineering Guidelines

- **Jetpack Compose & UDF**: Follow Unidirectional Data Flow—hoist state into ViewModels (`StateFlow` / immutable UI state), pass event lambdas to stateless composables, provide stable `key`s for `LazyColumn` / `LazyRow`, and avoid heavy allocations or side effects directly in composition.
- **UI Consistency**: Reuse design tokens from `ui/theme/` (`Color.kt`, `Type.kt`, `Shape.kt`, `Constants.kt`) and shared widgets in `ui/components/core/` instead of duplicating components or hardcoding styles.
- **Threading & Lifecycle**: Keep Room queries, file/image operations, and future camera/QR encoding or decoding off `Dispatchers.Main` using `viewModelScope` and `Dispatchers.IO`. Never retain `Activity` or `View` references in ViewModels or singletons.
- **Room Schema Safety**: Any changes to `Food`, `Category`, or `History` entities must update `AppDatabase` version and provide safe migration handling so existing user data is preserved.
- **Permissions & Privacy**: Request only necessary runtime permissions (e.g., camera/media access for QR scanning or food images) and validate external inputs (such as scanned QR payloads) before persisting to Room.

---

## Workspace Subagents & Workflows

Project-specific subagents live under `.agents/agents/`:
- **Business Analyst** (`.agents/agents/business-analyst/agent.md`): Decomposes feature requests (such as meal-time randomization filters or QR sharing/scanning) into BDD acceptance criteria, navigation/UI states, Room impacts, edge cases, and engineering subtasks.
- **Android Compose Developer** (`.agents/agents/android-compose-developer/agent.md`): Implements Kotlin, Jetpack Compose, Room, and Navigation features and verifies builds/tests.
- **Code Reviewer** (`.agents/agents/code-reviewer/agent.md`): Audits Compose performance, concurrency, Room integrity, navigation safety, and Android security with severity-ranked findings and diff remediations.

End-to-end delivery workflow:
- **Implement & Fix Skill** (`.agents/skills/implement-and-fix/SKILL.md`): Orchestrates `business-analyst` -> `android-compose-developer` -> `code-reviewer` and saves task, file, review, and UT reports under `./.agents/report/`.
