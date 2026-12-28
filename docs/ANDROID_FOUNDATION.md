# Android Foundation — Initial Implementation

**Status:** Source scaffold created; compilation and runtime verification pending.  
**Target branch:** `main`  
**Application ID / namespace:** `com.mmbazaar.admin`

## Implemented

- Single Android application module (`:app`) with Kotlin.
- Android Gradle Plugin 8.10.0 and Kotlin Android 2.2.10, matching the read-only old Admin source's declared plugin baseline.
- compileSdk/targetSdk 36, minSdk 23, Java/Kotlin bytecode target 17.
- Launcher Activity with a lightweight native Android bootstrap UI and system-bar inset handling.
- Manifest requests only INTERNET, disables backup and cleartext traffic.
- No Supabase credentials, API keys, service-role access, fake authentication, sector permissions or business operations.

## Deliberately not implemented yet

- Authentication/session and role/sector/action authorization: must follow verified backend contracts.
- Supabase client and repositories: pending current backend contract/schema/RLS inspection.
- Dashboard, Orders and sector features: no misleading placeholder navigation has been added.
- Local persistence, dependency injection and networking libraries: defer until a concrete feature contract requires them.
- Gradle wrapper: not committed because a verified wrapper JAR/distribution is not available in this environment.

## Verification limitation

The current execution environment has Java 21 but no Gradle executable and no Android SDK configured. Therefore Gradle sync, compilation, lint, unit tests, UI tests and runtime tests have **not been run**. Recheck toolchain availability in the next session. Do not mark this foundation VERIFIED until it is built and exercised on supported API levels/devices.
