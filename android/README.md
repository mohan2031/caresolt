# Care Solt Android

Native Android patient app for the existing Care Solt healthcare platform. This app is developed in this repository under `android/` and connects to the existing Supabase project; it does not create or replace the Care Solt website, backend, or database.

## Current implementation

- Kotlin and Jetpack Compose Android application.
- Patient account flows: email/password sign-in, sign-up, and password recovery.
- Supabase Auth and PostgREST client integration using the existing project URL and publishable client key.
- Patient session values are stored using Android encrypted preferences in the app.
- Live directory browsing: active hospitals, departments, doctors derived from active schedules, and available future fixed slots.
- Patient identity/profile lookup and a patient bookings query are implemented in the app data layer.
- English/Kannada interface strings and language toggle.
- Optional on-device AI UI/code is present but disabled by default. It is not part of the current release milestone.

## Booking is intentionally disabled

The app must not create appointments yet. The booking RPCs are marked unverified because their current security-definer behavior can find or create a patient using a phone number without a proven binding to the signed-in `auth.uid()`.

Do not enable `BOOKING_RPC_VERIFIED` or expose the booking action until all of the following are completed and reviewed:

1. A reviewed database migration binds each patient row to the authenticated user ID.
2. Row-level security and RPC authorization ensure a user can access only their own patient and appointment records.
3. Automated tests prove user A cannot read user B's appointments.
4. Tests prove a booking cannot create or book for another person's phone number.
5. Concurrency tests prove two users cannot reserve the same slot.
6. The tests run against the intended Supabase policies/RPCs, not mocked client-only behavior.

A successful Android compile or unit-test run does not prove these database security properties.

## Configure a local or CI build

No Supabase URL or key is hardcoded as a Gradle fallback. Supply the existing project's **publishable client key only** through either:

- `android/local.properties` (do not commit this file), or
- GitHub Actions repository Variables named `SUPABASE_URL` and `SUPABASE_PUBLISHABLE_KEY`.

Example `android/local.properties`:

```properties
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_your_public_client_key
```

A publishable key is intended for client applications, but it does not replace RLS. Never put a Supabase service-role or secret key in the Android app, source control, or build variables exposed to client builds.

## Build and verification

Requirements: JDK 17 and Android SDK 36.

The current GitHub Actions workflow installs Gradle 8.11.1 directly and runs the Android unit tests and debug APK assembly. A Gradle wrapper is not currently committed; add one later to pin the local build entry point and align local builds with CI.

The current unit tests cover limited client-side configuration/model-readiness behavior. They do **not** prove patient-to-user ownership, appointment isolation, RPC authorization, or slot concurrency.

## Explicitly out of scope for this milestone

- Enabling appointment booking.
- Reception, doctor queue, consultation, hospital-admin, or super-admin workflows in this Android app.
- Gemma/LiteRT on-device model enablement.
- CareSolt-GPT/MCP integration.
- Production website, Supabase schema, authentication, RLS, or deployment changes.

Keep this repository's Android patient app aligned with the existing Care Solt services. Do not create a second Care Solt project or Supabase project, replace the production backend, or fabricate patient, doctor, hospital, appointment, or queue data.
