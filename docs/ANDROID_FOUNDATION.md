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
- Gradle wrapper: committed in Target main (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar`, and properties targeting Gradle 8.11.1).

## Verification limitation

The current execution environment has Java 21 but no Gradle executable and no Android SDK configured. Therefore Gradle sync, compilation, lint, unit tests, UI tests and runtime tests have **not been run**. Recheck toolchain availability in the next session. Do not mark this foundation VERIFIED until it is built and exercised on supported API levels/devices.


## Authentication foundation follow-up — 2026-12-29

The Auth domain now includes:
- serialized `AdminSessionCoordinator`;
- `SupabaseAuthClient` with injected HTTPS project configuration, password sign-in, server current-user verification, refresh-token rotation, sign-out and minimal Admin/Staff REST projections;
- `AndroidKeystoreAdminSessionTokenStore` using AES-256-GCM;
- coroutines-core dependency for IO dispatch and mutex serialization.

These are source implementations only. The app composition root does not yet inject approved project configuration, the launcher UI is not a login flow, and business workspaces remain unexposed. Android build, unit/contract tests, live Auth/RLS and device tests are NOT RUN. The current environment has no Gradle executable or Android SDK. CORE-001 remains IN PROGRESS / NOT VERIFIED.


## Auth composition root and environment configuration — 2026-12-29

`AdminApplication` is registered as the application composition root and creates the Auth runtime only when the following non-secret client configuration is present:
- Gradle property or environment variable `MMBAZAAR_SUPABASE_URL`;
- Gradle property or environment variable `MMBAZAAR_SUPABASE_PUBLISHABLE_KEY`.

No configuration value is committed. Never provide a service-role key. If values are missing, Auth stays unavailable and the launcher explains the missing configuration. The login UI is not implemented, and business workspaces remain hidden. BuildConfig generation and Android runtime are unverified because Gradle/Android SDK are unavailable.


## Sign-in entry UI — 2026-12-29

The launcher now presents a native email/password sign-in form backed by the shared session coordinator, restores an existing session on launch, and renders loading/signed-out/access-denied/failure/configuration-missing states. Activity coroutine work is cancelled on destroy. Keystore and preference access is dispatched to IO.

A successful identity check does not open a business workspace; backend authorization defects and live RLS/permission tests remain unresolved. UI/keyboard/accessibility/device behavior and Android compilation have not been verified.


## Continuation verification correction — 2026-12-29

A fresh Target `main` inspection corrected the earlier toolchain note: the repository DOES contain `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` and `gradle/wrapper/gradle-wrapper.properties` (Gradle 8.11.1). The execution container has Java 21 but no installed Gradle executable and no Android SDK / ANDROID_HOME / ANDROID_SDK_ROOT. Therefore the wrapper is available in the repository, but Gradle sync/compile, lint and Android/JUnit tasks remain NOT RUN; no APK was built. Earlier statements that the repository had no wrapper are stale and superseded by this check.

Read-only live Supabase recheck of owner-approved project `bxffcrmelmrtircrmipp`: project `ACTIVE_HEALTHY`, PostgreSQL 17.12; 19 applied migration records; 42 public tables with RLS enabled; Edge Function `admin-image-upload` ACTIVE with JWT verification; current Supabase issue checks returned no findings (security/performance/health checks complete). No Auth users or business rows were created and no backend mutation was performed. The current public/private function inventory contains product READ and inventory purchase/adjustment operations but no product create/update/delete RPCs. Own Product create/edit/active-state controls must not be treated as backend-integrated until the mutation contract is implemented and tested. Supplier/Reseller policy-dependent operations remain governed by the approved open decisions.
