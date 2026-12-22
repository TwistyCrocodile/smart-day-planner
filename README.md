# Smart Day Planner

[![Tests](https://github.com/TwistyCrocodile/smart-day-planner/actions/workflows/tests.yml/badge.svg)](https://github.com/TwistyCrocodile/smart-day-planner/actions/workflows/tests.yml)

An Android app that turns a list of tasks into a schedule for the day. It plans around fixed weekly events and moves the remaining tasks when the day does not go as planned.

I made it for my own use. It works offline and keeps all data on the phone.

| Home | Generated schedule | Active day | Fixed events |
|---|---|---|---|
| ![Home screen](docs/screenshots/home.png) | ![Generated schedule](docs/screenshots/schedule.png) | ![Active day](docs/screenshots/active-day.png) | ![Fixed events](docs/screenshots/events.png) |

## Features

- **Schedule generation:** calculates the wake-up time from bedtime and sleep duration, then places the morning routine, tasks and breaks.
- **Fixed events:** weekly events such as classes keep their time, and tasks are placed around them.
- **Rescheduling:** completing, skipping or extending a task (+10 or +20 minutes) rebuilds the rest of the day.
- **Tasks that do not fit:** these are listed separately with a warning instead of being dropped.
- **Alarms:** notifications for wake-up and for the start of each task, restored after a phone restart.
- **History:** a daily summary of completed, skipped and unfinished tasks.

## Tech stack

- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- AlarmManager for alarms, SharedPreferences with JSON for storage
- JUnit 4, GitHub Actions
- Android 8.0 or later (minSdk 26, targetSdk 35)

## Project structure

```
app/src/main/java/com/example/smartdayplanner/
├── domain/         # Scheduling logic and models, no Android dependencies
│   ├── scheduler/  # Generating and rebuilding the day, progress, summaries
│   ├── alarm/      # Choosing which blocks need an alarm
│   └── model/
├── data/           # Local storage and Android alarms
└── presentation/   # Compose screens and navigation
```

The scheduling logic does not depend on Android, so it is tested with plain unit tests and no emulator.

## Tests

40 unit tests cover the scheduling logic, for example:

- a task that overlaps one or several fixed events
- a task that is too long for the rest of the day
- finishing a task early so that a task that did not fit now does
- extending a task up to the start of a fixed event
- tasks with the same title
- alarms for blocks that are already in the past

```bash
./gradlew testDebugUnitTest
```

The tests also run on GitHub Actions on every push.

## Build and run

You need JDK 17 and the Android SDK (API 35). Open the project in Android Studio, or run:

```bash
./gradlew assembleDebug
```

The APK is saved to `app/build/outputs/apk/debug/app-debug.apk`.

## Known limitations

- The morning routine is not moved if it overlaps a fixed event.
- After a task is completed early, the next one is moved to the start time of the completed task, not to the current time.
- Dates and times are typed by hand; there are no pickers.
- The planning day ends at midnight.
