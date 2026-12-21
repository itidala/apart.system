# Apart System

An Android application for apartment communities. Residents can review dues, track shared expenses and vote on proposals.

## Explore the code

Start in [MainActivity](app/src/main/java/com/example/MainActivity.kt) for the Compose interface. Follow state through [MainViewModel](app/src/main/java/com/example/viewmodel/MainViewModel.kt) to the [repository](app/src/main/java/com/example/data/Repository.kt).

| Area | Source |
| --- | --- |
| Dues, expenses and votes | [Models](app/src/main/java/com/example/data/Models.kt) |
| Room storage | [Database](app/src/main/java/com/example/data/AppDatabase.kt) and [queries](app/src/main/java/com/example/data/Daos.kt) |
| Firestore synchronization | [Sync manager](app/src/main/java/com/example/data/FirebaseSyncManager.kt) |

## Run locally

1. Open the root folder in Android Studio and install Android SDK 35.
2. Review [.env.example](.env.example) and the [build configuration](app/build.gradle.kts). Keep credentials and signing keys outside version control.
3. Sync Gradle, select the debug variant and run on Android 7.0 (API 24) or later.

Use a separate Firebase test project and fictional resident records to test synchronization.
