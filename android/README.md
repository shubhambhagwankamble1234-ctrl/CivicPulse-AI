# CivicPulse AI — Android Mobile Application

**Institution:** MIT Academy of Engineering, Alandi, Pune
**Department:** Computer Science and Engineering (AIML) · Academic Year 2026–2027
**Team:** Shubham Bhagwan Kamble, Swarali Patil, Shreyash Narlawar, Yash Deshmukh, Kshitij Wakpanjar

## Architecture Overview

```
+-------------------------------------------------------------------+
|                   ANDROID APP (Jetpack Compose)                   |
|  Splash -> Onboarding -> Auth -> Citizen / Admin NavGraph         |
|  ViewModels (Auth, Report, Admin) -> CivicPulseRepository         |
|  EncryptedSharedPreferences (JWT) + OkHttp AuthInterceptor        |
|  Retrofit 2 + Coil (Images) + FusedLocationProvider (GPS)         |
+---------------------------------+---------------------------------+
                                  | HTTPS REST API (/api/v1/*)
                                  v
+-------------------------------------------------------------------+
|                     FLASK / EXPRESS BACKEND                       |
|  Auth (/auth/register, /auth/login, /auth/me)                     |
|  YOLO11n ONNX Vision Analysis (POST /reports/analyze)             |
|  Reports CRUD + Admin Role Enforcement (PATCH /reports/:id/status)|
+---------------------------------+---------------------------------+
                                  |
          +-----------------------+-----------------------+
          v                                               v
+-----------------------+                       +-----------------------+
|  Supabase PostgreSQL  |                       |   Supabase Storage    |
|  users & reports      |                       |  civicpulse-reports   |
+-----------------------+                       +-----------------------+
```

## APK Build Instructions

1. Open `/android-app` in **Android Studio Ladybug (2024.2+)** or newer.
2. Wait for Gradle Sync to finish with JDK 17.
3. Update `BASE_URL` in `app/build.gradle.kts` if pointing to a local or staging server (`https://civicpulse-ai-3uy4.onrender.com/` by default).
4. **Debug APK:** `Build -> Build Bundle(s) / APK(s) -> Build APK(s)` or run `./gradlew assembleDebug`.
5. **Release APK:** `Build -> Generate Signed Bundle / APK -> APK`, select your keystore, and build `app-release.apk`.

## Project Demonstration Guide

1. **Launch & Onboarding:** Show Splash Screen transitioning into the 3-slide Onboarding flow.
2. **Citizen Registration & Login:** Register a citizen account and verify persisted login after app restart.
3. **AI Detection Flow:** Tap **New Report**, capture or pick an image (<5 MB JPG/PNG/WEBP), show the backend YOLO11n detection boxes and suggested category, review/adjust category, tag GPS coordinates, and submit.
4. **Tracking:** Open **My Reports**, filter by Pending / In Progress / Resolved, and show the 3-stage progression timeline in Report Details.
5. **Admin Verification:** Log in as Admin, inspect dashboard summary counters, search/filter reports, update a report status to `In Progress` or `Resolved`, and switch back to the citizen account to show the synchronized status.
