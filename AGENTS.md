# AGENTS.md — HydraPulse Development Rules

1. **100% Offline-First & Zero-Cost**: Strictly use on-device Android resources only. Never add `INTERNET` or `ACCESS_NETWORK_STATE` permissions, cloud APIs, Firebase, analytics/telemetry, or paid SDKs.
2. **Commercial Open-Source Compliance**: Only use commercially compatible AndroidX, Kotlin, and Apache-2.0/MIT open-source dependencies safe for Google Play Store distribution.
3. **Deterministic Science & Honest Sensors**: Keep `HydrationCalculator` purely deterministic and unit-tested. Never fabricate sensor values; disable optional hardware step-counter inputs gracefully when the device lacks `Sensor.TYPE_STEP_COUNTER`.
4. **No Placeholder Screens**: Every Compose screen, Canvas chart, notification action, and Glance widget must be fully wired to Room and DataStore.
5. **Gradle Verification**: Before completing any task or PR, run `./gradlew testDebugUnitTest assembleDebug lintDebug` and ensure zero errors.
