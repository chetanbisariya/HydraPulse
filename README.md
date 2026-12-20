# HydraPulse — Offline Water Intake Calculator & Smart Reminder

**HydraPulse** (`com.exainfra.hydrapulse`) is a 100% offline-first Android (API 35+ / Android 15+) application built with Kotlin, Jetpack Compose (Material 3), Room, DataStore, `AlarmManager`, `WorkManager`, and Jetpack Glance.

## Key Capabilities
- **Zero Network Permissions:** No `INTERNET` permission, no cloud dependencies, no recurring costs.
- **Deterministic Scientific Hydration Engine:** Computes daily fluid targets from weight, age, biological sex, activity level, workout duration/intensity, local climate/heat stress, optional hardware step count, and pregnancy/lactation modifiers, with an itemized breakdown.
- **Beverage Effective Hydration:** Accounts for hydration factors across Water (100%), Electrolyte/ORS (110%), Milk (105%), Herbal Tea (98%), Tea (95%), Juice (85%), Coffee (80%), and Soda (75%).
- **Local Reminder Engine:** Supports interval and custom-time schedules, quiet hours, auto-pause when daily goal is reached, interactive notification quick-log buttons (`+250 mL`, `+500 mL`, `Snooze 15m`), and automatic reboot/timezone rescheduling.
- **Material 3 Compose UI & Glance Widget:** Animated Canvas water-wave gauge, 7/30-day history bar chart, monthly goal heatmap, custom container presets, local JSON/CSV export & import via SAF, and a Jetpack Glance home screen widget.
- **13 Localizations:** English, Hindi, Tamil, Telugu, Kannada, Malayalam, Bengali, Marathi, Gujarati, Spanish, French, German, and Arabic (RTL).

## Opening & Building in Android Studio
1. Open the `HydraPulse` directory in Android Studio (Ladybug or newer, JDK 17+, Android 15 / API 35+ device or emulator).
2. Let Gradle sync using the bundled `gradle/libs.versions.toml` catalog.
3. Run unit tests and debug build:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug lintDebug
   ```

> **Wellness Notice:** Hydration calculations provide general wellness guidance for healthy adults and are not medical advice.
