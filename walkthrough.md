# Security Summary

## Scope of Review
A full security review and hardening pass was completed across the Uttargram School Android application (`com.aistudio.uttargramschool.mknqzp`) and its Cloud Firestore backend rules (`firestore.rules`), covering:
- **Network & URL Validation (`SchoolSecurity.kt`, `MediaDocumentHelper.kt`, `network_security_config.xml`)**: In-app portal navigation, official website photo imports, online meeting links, recorded video playback URLs, and app update URLs.
- **Firebase App Check & Integrity (`AppCheckInitializer.kt`, `SchoolSecurity.kt`, `SettingsScreen.kt`)**: Hardware-backed Google Play Integrity attestation (`PlayIntegrityAppCheckProviderFactory`) in release builds and `DebugAppCheckProviderFactory` in debug builds, protecting Firestore/Firebase backend APIs from unauthorized app clones or tampered requests.
- **Data Persistence & Backend Access Control (`firestore.rules`, `StudentsRepository.kt`, `SchoolRepository.kt`)**: Role-based access control (Primary Admin, Delegated Admin, Assistant Teacher, Verified Guardian/Applicant), guardian phone isolation, email identity binding, classroom CCTV stream validation (`cctv_rooms`), and staff-only letterhead pad archive (`letterhead_pads`).
- **Local Access Control & Session Protection (`PinPreferencesRepository.kt`, `SchoolApp.kt`, `MainActivity.kt`)**: Staff PIN hashing, weak PIN prevention, background inactivity re-locking, and screenshot/screen-capture protection (`FLAG_SECURE`).
- **Build & Packaging Hardening (`AndroidManifest.xml`, `proguard-rules.pro`, `file_paths.xml`)**: Cleartext traffic blocking, disabled automatic backups, restricted `FileProvider` exports, and release log stripping.

## Key Mitigations Applied
1. **Firebase App Check with Play Integrity (`AppCheckInitializer.kt`, `MainActivity.kt`, `app/build.gradle.kts`)**:
   - Enabled `com.google.firebase:firebase-appcheck-playintegrity` and `firebase-appcheck-debug` via Firebase BoM and initialized `Firebase.appCheck.installAppCheckProviderFactory(...)` before UI rendering or Firestore initialization so all release backend traffic carries Play Integrity attestation tokens.
   - Added App Check status visibility inside `DeviceSecurityAudit` (`SettingsScreen.kt`).
2. **Strict Public HTTPS & Internal-Network URL Guard (`SchoolWebsiteSecurity.isSafePublicHttpsUrl`)**:
   - All user-entered or stored remote URLs (app update APK links, live online class meeting links, recorded lecture video links, classroom CCTV live feeds in `cctv_rooms`, and student photo URLs) require `https://` on port `443`, disallow embedded credentials (`user@host`), disallow whitespace/control characters, and block loopback, private, CGNAT, and link-local targets across both Android Kotlin code and Cloud Firestore CEL rules (`isSafeHttpsUrl`).
   - `classifyNavigationTarget` blocks `blob:` URIs and refuses external cleartext `http://` links outside automatic HTTPS upgrades for the official school and Rajshahi Education Board domains.
   - `openExternalUrlSafely` in `SchoolPortalScreen.kt` fails closed when blocked, and WebViews clear cache on disposal.
3. **Server-Side Zero-Phone Isolation, Classroom CCTV Privacy & Letterhead RBAC (`firestore.rules`, `OnlineClassesScreen.kt`)**:
   - Shared read access to notices, attendance, routines, syllabi, parent portals, staff profiles, photo gallery, online classes, recorded classes, and `cctv_rooms` requires `hasVerifiedEmail()`.
   - `students/{studentId}` enforces `data.phone == ''` and `parent_portals/{studentId}` enforces `maskedPhone == ''` at the rule level, keeping guardian phone numbers isolated in Admin-only `student_contacts/{studentId}`.
   - Classroom CCTV "Who is in class" (`কে ক্লাসে আছে`) dialog enforces view-level privacy: Staff see marked Present/Late/Absent student names & rolls without phone PII, while Guardians see only aggregate attendance counts and active teacher/subject without peer student identities.
   - `letterhead_pads/{docId}` restricts all reads, creates, and updates to verified Staff (`isStaff()`), enforces `creatorEmail.lower() == callerEmail()`, and restricts deletes to Admin (`isAdmin()`).
4. **Staff PIN Hardening & Automatic Background Lock (`PinPreferencesRepository.kt`, `SchoolApp.kt`, `MediaDocumentHelper.kt`)**:
   - Staff PINs use 120,000-iteration PBKDF2-HMAC-SHA256 with unique 16-byte random salts and constant-time digest comparison (`MessageDigest.isEqual`), reinforced with `isWeakPin` checks and 60-second background inactivity locking.
   - Local recorded video path resolution (`resolvePlayableVideoUri`) enforces canonical path containment inside `filesDir/recorded_videos`.
   - `proguard-rules.pro` strips `android.util.Log.v/d/i` calls in minified builds.

---

## PoC Verification

All mitigations were verified with automated JVM unit tests (`ExampleUnitTest.kt`) and Cloud Firestore emulator rule tests (`firestore.test.js`):

1. **SSRF, UserInfo Spoofing, and External Cleartext URL Rejection (including CCTV Streams)**
   - *Vector*: `https://169.254.169.254/latest/meta-data`, `https://10.0.0.1/admin`, `https://192.168.1.50/stream`, `http://192.168.1.50/stream`, `https://[::1]/local`, `https://user@evil.com/x`, `https://uttargramblhighschool.edu.bd:8443/x`, `http://example.com/app.apk`.
   - *Outcome*: Rejected by `SchoolWebsiteSecurity.isSafePublicHttpsUrl` on Android and rejected with `PERMISSION_DENIED` by `isSafeHttpsUrl` in Firestore rules for `cctv_rooms.streamUrl`, `students.photoUrl`, `parent_portals.photoUrl`, `school_config/app_update.apkDownloadUrl`, `online_classes.meetingUrl`, and `recorded_classes.videoUrl`.

2. **Guardian Phone Isolation, Email Spoofing, and Letterhead Pad RBAC**
   - *Vector A*: Admin attempting to write non-empty `phone` into `students/{id}` or non-empty `maskedPhone` into `parent_portals/{id}`.
   - *Outcome*: Denied by Firestore security rules; guardian phone numbers remain isolated inside Admin-only `student_contacts/{id}`.
   - *Vector B*: Guardian or unauthenticated caller attempting to read/write `letterhead_pads/{id}`, Teacher attempting to delete `letterhead_pads/{id}`, or Staff attempting to spoof another teacher's `creatorEmail`.
   - *Outcome*: Denied by Firestore security rules (`PERMISSION_DENIED`).

3. **Weak Staff PIN & Auto-Lock Verification**
   - *Vector*: Setting a PIN to `1234`, `0000`, `7777`, `123456`, or `< 4` chars.
   - *Outcome*: Rejected by `PinCryptoHelper.isWeakPin` and `PinPreferencesRepository.changePin`; non-trivial PINs (`8492`, `Ug#9482`) succeed.

4. **2026–2027 Syllabus Seeds, Letterhead Table Encoding & Live CCTV Status Logic**
   - *Vector*: All 112 syllabus entries (`৬`–`১০`), escaped table delimiters (`|`, `;`, `\`, `\n`), and live period/topic/attendance aggregation.
   - *Outcome*: Verified in `ExampleUnitTest.kt` to pass schema length bounds, lossless table round-tripping, and accurate live room classification.

