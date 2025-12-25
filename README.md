# Miniban

An Android Kanban board built with Jetpack Compose and Material 3. It fetches tasks from a REST API and lets you browse columns and move tasks between columns.

## Overview

Miniban displays three standard Kanban columns — "To Do", "In Progress", and "Done" — and loads tasks from a backend over HTTP. Tasks are shown as a single, focusable card with details and simple navigation controls. A dropdown on the column header lets you move the current task to another column by issuing an update request to the backend.

## Tech Stack

- Jetpack Compose + Material 3 UI
- Kotlin coroutines for async work
- Retrofit 2 + Gson converter for networking
- Android SDK 35 (minSdk 29)

Key Gradle config: `app/build.gradle.kts:1`

```kotlin
android {
    namespace = "com.example.miniban"
    compileSdk = 35
    defaultConfig { minSdk = 29; targetSdk = 35 }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
    kotlinOptions { jvmTarget = "11" }
}
```

## Project Structure

```
Miniban/
├─ app/
│  ├─ src/main/
│  │  ├─ AndroidManifest.xml
│  │  ├─ java/com/example/miniban/
│  │  │  ├─ MainActivity.kt
│  │  │  ├─ network/
│  │  │  │  ├─ ApiService.kt
│  │  │  │  ├─ RetrofitClient.kt
│  │  │  │  └─ Task.kt
│  │  │  └─ ui/theme/ (Color.kt, Theme.kt, Type.kt)
│  │  └─ res/ (themes, strings, icons)
│  └─ build.gradle.kts
├─ build.gradle.kts
├─ settings.gradle.kts
└─ gradle.properties
```

Notable files:

- Entry point activity: `app/src/main/java/com/example/miniban/MainActivity.kt:1`
- Compose theme: `app/src/main/java/com/example/miniban/ui/theme/Theme.kt:1`
- Retrofit service: `app/src/main/java/com/example/miniban/network/ApiService.kt:1`
- Retrofit client and base URL: `app/src/main/java/com/example/miniban/network/RetrofitClient.kt:1`
- Task data model: `app/src/main/java/com/example/miniban/network/Task.kt:1`

## UI and Behavior

- Columns: fixed to ["To Do", "In Progress", "Done"].
- Fetch: On first composition, tasks load via `RetrofitClient.apiService.getTasks()` on a background dispatcher.
- Filtering: The UI filters tasks by the currently selected column.
- Navigation: Large left/right areas switch columns; up/down areas switch the current task within a column.
- Update: Column header dropdown triggers `PUT /tasks/{task_id}` with `{"status": "…"}` to move a task to another column. After a reported success, the UI jumps to the selected column.
- Error/loading: Shows a centered "Loading…" message or an error string on failure.

Primary composable: `KanbanBoard` in `MainActivity.kt:35` encapsulates state (tasks, loading/error, current column/task) and network calls.

## Networking

- Base URL: `RetrofitClient` uses `https://b21fa050ad89.ngrok-free.app/` (`RetrofitClient.kt:5`). This looks like a temporary ngrok endpoint; expect it to expire.
- API interface: `ApiService.kt:1`
  - `GET /tasks` → `Response<List<Task>>`
  - `PUT /tasks/{task_id}` → `Response<Task>` with body `{"status": "To Do|In Progress|Done"}`
- Model: `Task.kt:1`
  - Fields: `id: Int, title: String, description: String, status: String, priority: String, due_date: String?`

Example JSON (single task):

```json
{
  "id": 42,
  "title": "Write README",
  "description": "Document the Miniban repo",
  "status": "In Progress",
  "priority": "High",
  "due_date": "2025-01-01"
}
```

## Build and Run

Prerequisites:

- Android Studio (Giraffe or newer recommended)
- JDK 11
- Android SDK 35

Android Studio:

1. Open the project folder.
2. Let Gradle sync dependencies.
3. Run the `app` configuration on a device/emulator.

Command line:

```bash
./gradlew assembleDebug
./gradlew :app:installDebug
```

Networking note: The app needs a reachable backend at the configured base URL. If you run the backend locally with an emulator, you may need `adb reverse tcp:PORT tcp:PORT` or use `10.0.2.2` for emulator access.

## Configuration

- To change the backend, edit `BASE_URL` in `app/src/main/java/com/example/miniban/network/RetrofitClient.kt:5`.
- Recommended: expose the base URL via `BuildConfig` or `gradle.properties` rather than hardcoding. For example:

```kotlin
// app/build.gradle.kts
defaultConfig { buildConfigField("String", "BASE_URL", '"https://example.com/"') }

// RetrofitClient.kt
private const val BASE_URL = BuildConfig.BASE_URL
```

## Observations and Limitations

- After updating a task’s status, the in-memory `tasks` list is not mutated nor re-fetched. The UI switches columns but won’t show the moved task in its new column unless a refresh is implemented. Consider reloading or updating the local list on success.
- Error handling is basic (message string); there’s no retry or offline support.
- No task creation/deletion, only read and status updates.
- No tests present under `app/src/test` or `app/src/androidTest`.
- Some unused/duplicated imports in `MainActivity.kt` could be cleaned up.

## Possible Next Steps

- Add refresh/reload and optimistic local state updates after `PUT`.
- Move base URL to `BuildConfig` and support per-build-type endpoints.
- Introduce basic unit/UI tests.
- Add task CRUD and swipe/gesture support for navigation.
- Improve error UX and empty states.

## License

No license file was found in this repository. Add one if you plan to distribute the app.

