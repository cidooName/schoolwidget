# School Widget Public

Customizable Android school timetable and home-screen widgets. The project is not tied to a particular school or class: each user enters their own subjects, classrooms and bell times.

## Features

- Current and next lesson information.
- Per-day subjects, short names and classrooms.
- Separate bell schedule for each weekday.
- Optional classroom groups (no group / group 1 / group 2).
- Large, 2×1 and 1×1 countdown widgets, plus an attendance shortcut widget.
- Widget appearance customization and optional gallery image.
- Optional vibration reminders before lessons.
- Arrival/departure attendance log and weekly statistics.
- Lock-screen notification where supported by Android and the device firmware.

## First setup

1. Open the **Lessons** tab.
2. Enter subjects and classrooms for each school day. Leave non-school days empty.
3. Open **Bells for this day** and edit each lesson's start and end times. Add or remove lesson rows as needed.
4. In **More**, enter a timetable/class name and select a group if your school uses separate classrooms for groups.
5. Enable reminders if desired and grant notification permission.
6. Add widgets from your launcher's widget picker.

The first-run timetable has no pre-filled subjects or classrooms. Bell times are only a neutral editable starting template (08:00 start, 45-minute lessons, 10-minute breaks); adjust them to your own school. The built-in week is Monday–Saturday; Sunday is treated as a day off.

## Build with Android Studio

1. Install Android Studio and Android SDK Platform 35.
2. Open this folder (the one containing `settings.gradle.kts`) in Android Studio.
3. Wait for Gradle Sync, then select **Build → Make Project**.
4. To create a debug APK, run the Gradle task `assembleDebug`.

Project settings: Android Gradle Plugin 8.7.3, Gradle 8.9, Kotlin 2.0.21, JDK 17, compileSdk 35, minSdk 26.

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

## Separate test/public package

This distribution uses application ID `com.school.widget.public` and display name **School Widget Public**. It is intentionally separate from the personal package `com.school.widget`, so both can be installed on one Android device at the same time. The Kotlin namespace remains `com.school.widget`.

## Data and privacy

The timetable, profile name, widget settings, reminder settings and attendance history are stored locally on the device. The app does not require an account or use a project-owned server/cloud sync. Removing the app may remove its local data, so keep a backup of anything important before uninstalling or resetting it.

## Known limitations

- Lock-screen widgets depend on device/Android support; the app can also show a notification.
- Timely background reminders may require notification and background activity permissions in the device's battery settings.
- The built-in week is Monday–Saturday; Sunday is considered a day off.

## License

No open-source license has been selected yet. A public GitHub repository allows people to view the source, but does not automatically grant permission to reuse, modify or redistribute it. Add a license file once the project owner chooses the terms.
