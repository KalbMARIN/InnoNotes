<p align="center">
  <img src="docs/images/app_icon.png" width="96" alt="InnoNotes icon" />
</p>

<h1 align="center">InnoNotes</h1>

<p align="center">
  A note-taking app for <b>Android</b> and <b>Desktop</b> built with <b>Kotlin Multiplatform</b> and <b>Compose Multiplatform</b>:<br/>
  notes sync through Supabase, and folders can be shared with other people by email.
</p>

<p align="center">
  <img src="docs/images/hero.png" alt="InnoNotes on Android: folders, notes in a folder and the note editor" />
</p>

## Features

- **Folders and notes.** Notes are made of text and image blocks; folders show how many notes they hold, and notes show readable dates ("Today, 9:41 AM", "Dec 9").
- **Cloud sync.** Every change goes to Supabase first, and the local Room database works as an offline cache: notes stay readable without a network, and pull-to-refresh brings in changes from other devices.
- **Folder sharing.** The owner adds people by email; members can read and edit notes in the folder, and only the owner manages members or deletes the folder. Shared folders get a badge.
- **Accounts.** Email sign-up and sign-in, including email confirmation. Signing out wipes the local cache, so the next person on the device never sees someone else's notes.
- **Two platforms, one codebase.** Business logic and UI live in a shared module; Android and Desktop (JVM) apps are thin entry points.
- **Localization.** English by default, Russian included; the time format follows the system 12/24-hour setting.

<p align="center">
  <img src="docs/images/screens.png" alt="Sign-in, note editor, folder sharing and the folder list" />
</p>

## Tech stack

| Area | Tools |
|---|---|
| Language and platforms | Kotlin 2.4, Kotlin Multiplatform (Android, JVM Desktop) |
| UI | Compose Multiplatform 1.11, Material 3, Navigation Compose, Coil 3 |
| Architecture | Clean Architecture (data / domain / presentation), MVVM, `StateFlow`, Koin DI |
| Local storage | Room 2.7 (KMP) with the bundled SQLite driver |
| Backend | Supabase: Auth, Postgres via PostgREST, Row Level Security, SQL migrations |
| Networking | supabase-kt 3, Ktor client, kotlinx.serialization |
| Tests | kotlin-test, kotlinx-coroutines-test, in-memory Room, fakes for remote data sources |

## Architecture

```mermaid
flowchart LR
    UI["Compose screens"] --> VM["ViewModels<br/>(StateFlow)"]
    VM --> UC["Use cases"]
    UC --> R["Repositories"]
    R -->|"1. write"| Remote["Supabase<br/>(Postgres + RLS)"]
    R -->|"2. cache"| Room[("Room")]
    Room -->|"Flow"| R
```

- **The cloud is the source of truth, Room is a cache.** Writes go to Supabase first and only then into Room with the server id. Sync mirrors the server state locally, including deletions, so a folder you lose access to disappears from the device too.
- **The UI only reads from Room**, through `Flow`, so screens update the same way whether a change came from this device or from a sync.
- **Access control lives in the database.** Row Level Security policies decide who can see and change folders and notes; sharing goes through `security definer` functions (`share_folder`, `get_folder_members`) that check ownership themselves. The client only holds the public (publishable) Supabase key.
- **Network code sits behind interfaces** (`FolderRemoteDataSource`, `NoteRemoteDataSource`, `SharingRemoteDataSource`), so repositories are tested against in-memory Room and fakes.

## Project structure

```
shared/                      # common code for both apps
  src/commonMain/kotlin/…
    data/                    # Room entities and DAOs, Supabase data sources, repositories
    domain/                  # models, repository interfaces, use cases
    presentation/            # ViewModels, Compose screens, navigation, theme
  src/commonMain/composeResources/
    values/                  # English strings (default)
    values-ru/               # Russian strings
  src/jvmTest/               # unit and integration tests
androidApp/                  # Android entry point
desktopApp/                  # Desktop (JVM) entry point and app icons
supabase/                    # SQL migrations and an access-rules check script
docs/                        # design specs, implementation plans, screenshots
```

## Getting started

**Requirements:** Android Studio (or IntelliJ IDEA) with the Android SDK; JDK 21 — Gradle can provision it automatically.

```bash
# Desktop app
./gradlew :desktopApp:run

# Android app (debug APK)
./gradlew :androidApp:assembleDebug

# Tests
./gradlew :shared:jvmTest
```

**Backend.** The app is configured for the project's Supabase instance in `shared/src/commonMain/kotlin/.../data/remote/SupabaseProvider.kt`. It runs on the Supabase free tier, which pauses after a week without activity. To use your own backend, create a Supabase project, apply the migrations from [`supabase/migrations`](supabase/migrations) in order, and put your project URL and publishable key into `SupabaseProvider.kt`. [`supabase/tests/folder_sharing_check.sql`](supabase/tests/folder_sharing_check.sql) verifies the access rules end to end.

## Testing

Around 150 tests run on the JVM:

- repositories against an in-memory Room database with fake Supabase data sources: sync that keeps or removes data correctly, offline errors, notes that became unavailable;
- ViewModels with fake repositories: sign-in and sign-up flows, refresh errors, sharing errors, the start screen after sign-out;
- formatting and localization: note counts with plural rules, dates in English and Russian, 12- and 24-hour time.

The SQL check script covers the database side: who can read and write folders and notes, sharing by email (case and spaces, unconfirmed accounts, duplicates), and that members cannot delete a shared folder.

## How it was built

The project started during my internship at Innowise as a mentored project and continued as a portfolio project. Before that I spent about 11 years as a UX/UI designer, so I treated the interface like a product: a design review of every screen, a prioritized list of fixes, and polishing passes I picked and checked myself (the note editor follows my own mockup).

Development was done together with an AI coding assistant ([Claude Code](https://claude.com/claude-code)) under a strict process that I set up and drove:

1. **Spec** — a short design document with goals, non-goals and the decisions behind them ([`docs/superpowers/specs`](docs/superpowers/specs)).
2. **Plan** — tasks with exact interfaces, tests and dependencies ([`docs/superpowers/plans`](docs/superpowers/plans)).
3. **Test-driven implementation** — a failing test first, then the code, one task per branch.
4. **Review** — an independent code review of every change by a separate reviewer agent, plus manual checks on the Android emulator and on Desktop.
5. **Pull request** — every change landed through a PR with a description of what was done, what was checked and what was left out ([closed PRs](https://github.com/KalbMARIN/InnoNotes/pulls?q=is%3Apr+is%3Aclosed)).

Commits written with the assistant are marked with `Co-Authored-By`. I set the goals and scope, made or approved every product, design and architecture decision, tested the app by hand and decided what got merged.

## Author

**Artem Belonozhko** — mobile developer (Android, Kotlin Multiplatform) with a background in UX/UI design. GitHub: [@KalbMARIN](https://github.com/KalbMARIN)
