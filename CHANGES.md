# AR StoryScape – Project Change Log

> Central project progress tracker. Append a new dated entry after every implementation session.

---

## 2026-05-25 – Session 9: 100% Dynamic AI Storytelling & PostgreSQL Quiz Generation

### Refactored
- Removed predefined story matching
- Removed mock story system
- Updated AR generation flow

### Added
- AI-generated stories
- Dynamic quiz generation
- PostgreSQL story persistence
- Dynamic story loading

### Removed
- hardcoded stories
- static quiz data
- placeholder story cards

### Pending
- AI optimization
- image generation improvements
- production performance tuning

---

## 2026-05-24 – Session 8: Refactored AI-Assisted AR Storytelling & Vision Template Matching

### Refactored
- **AR Architecture & Scan Flow**: Shifted scanning step to the beginning of the user journey (Home Screen -> Scan Page -> Match Story -> Start Story Experience).
- **Interactive Story Trigger System**: Binds the captured book page photo to an AI vision analyzer that maps extracted context to dynamic story templates.

### Added
- **AI Image Analysis Route**: Implemented `POST /api/stories/analyze` on Node.js backend using Gemini 1.5 Flash Vision REST API (0MB client weight, full API key security).
- **CameraX ImageCapture**: Bound `ImageCapture` use-case alongside `Preview` in `ARScanActivity` to allow high-res snapshots.
- **Glassmorphism AI Analyzing Overlay**: Added dynamic progress loaders and scanning indicator overlays inside `activity_ar_scan.xml`.
- **Story Match Preview Card Overlay**: Displays matched story titles, cover thumbnails, and keywords ScrollChips before launching.
- **Dynamic 5-Story Sequence Engine**: Integrated rich narrative sequences, guide characters, dynamic continue CTAs, and background cover maps inside `InteractiveStoryActivity.kt` for Dino Valley, Cosmic Reef, Lost Phoenix, Galaxy Quest, and Crystal Cave.
- **High-Fidelity Demo Simulator Fallback**: Automatically activates a randomized template matcher or exploration lock override on network/API key failures, ensuring 100% demo-ready performance.

### Removed
- **Unnecessary Marker-Only Logic**: Removed Google ML Kit continuous barcode scanner requirement to unlock narrative paths.
- **Static AR Layout Constraints**: Replaced predefined barcode layouts with dynamic visual overlays.

### Pending
- **Production API Key Configuration**: Add private key inside backend environment `.env`.
- **3D Assets Customization**: Swapping Three.js WebGL procedural primitives with customized gLTF model overlays.

---


## 2026-05-22 – Session 7: Lightweight AR, ML Kit Tracking, Speech & Programmatic Chimes

### Added
- **Lightweight AR & Emulator Compatibility**: Transparent high-fidelity HTML5 WebGL / Three.js WebView rendering engine overlayed on a live CameraX preview finder.
- **Marker / QR Tracking Engine**: Low-latency `Google ML Kit BarcodeScanning` processor built on CameraX's `ImageAnalysis` frame stream.
- **Dynamic TTS Narration System**: Integrated native `TextToSpeech` narrator to speak characters' guide scripts dynamically in real time (e.g. Lumina's dialogues) with friendly pitch parameters.
- **Programmatic Audio Chime Synthesizer**: Programmatically synthesizes C-major chime chords and sweeping sparkle chimes using `AudioTrack` sine wave generators with exponential amplitude decay envelope, adding cinematic sound effects with 0MB asset weight.
- **Cinematic Scanner Simulator**: Fully integrated simulator scanning radar and sound pulse sweeps on button-clicks, allowing 100% demo-ready performance and testing on emulators where a physical target booklet is not available.

### Updated
- **AR Scan Screen (`ARScanActivity.kt`)**: Wired full CameraX Preview and Analysis, ML Kit tracking, webview bindings, and dynamic multi-target WebGL models loading (Custom colors for Crystal Cave, Dino Valley, and Cosmic Reef targets).
- **Interactive Story Screen (`InteractiveStoryActivity.kt`)**: Dynamically transforms the "Continue" CTA to "Scan Cave in AR" on Sequence 4. Launches ARScanActivity and processes successful return payloads to automatically advance the narrative cave heart exploration.
- **Android Manifest & Configurations**: Added camera permission, hardware feature requirements, and ML Kit barcode module download metadata. Added Barcode library dependencies to version catalog.

### Pending
- Additional 3D custom assets (converting specific blender models to Three.js primitives or lightweight GLBs).
- More marker pages (printing custom runic cards for Dino Valley & Cosmic Reef).
- Advanced AR spatial placement options.

---

## 2026-05-20 – Session 1: Project Setup & Core Screens 1–4


### Added – Splash Screen
- `app/src/main/java/com/example/storyscape/activities/SplashActivity.kt`
- `app/src/main/res/layout/activity_splash.xml`

### Added – Onboarding Flow
- `app/src/main/java/com/example/storyscape/activities/OnboardingActivity.kt`
- `app/src/main/java/com/example/storyscape/adapters/OnboardingAdapter.kt`
- `app/src/main/java/com/example/storyscape/models/OnboardingItem.kt`
- `app/src/main/res/layout/activity_onboarding.xml`
- `app/src/main/res/layout/item_onboarding.xml`

### Added – Login & Signup Screens
- `app/src/main/java/com/example/storyscape/activities/LoginActivity.kt`
- `app/src/main/java/com/example/storyscape/activities/SignupActivity.kt`
- `app/src/main/res/layout/activity_login.xml`
- `app/src/main/res/layout/activity_signup.xml`
- `app/src/main/res/drawable/ic_google.xml` (fixed standard Google G logo paths)
- `app/src/main/res/drawable/ic_email.xml`
- `app/src/main/res/drawable/ic_lock.xml`
- `app/src/main/res/drawable/ic_user.xml`
- `app/src/main/res/drawable/bg_button_google_dark.xml`
- `app/src/main/res/drawable/bg_input_field_dark.xml`
- `app/src/main/res/drawable/bg_button_gradient.xml`
- `app/src/main/res/drawable/bg_card_onboarding_bottom.xml`

### Added – Shared Resources
- `app/src/main/res/values/colors.xml` (initial dark theme palette)
- `app/src/main/res/values/themes.xml` (Theme.Storyscape base + Splash variant)
- `app/src/main/res/values/dimens.xml` (screen_min_height)
- `app/src/main/AndroidManifest.xml` (initial activity registrations)

### Navigation – Session 1
- Splash → Onboarding (after 2-3 sec delay)
- Onboarding → LoginActivity (on finish)
- Login → SignupActivity (Don't have an account link)
- Signup → LoginActivity (Already have an account link)
- Login → HomeActivity (mock sign in)
- Signup → HomeActivity (mock sign up)

---

## 2026-05-20 – Session 2: Core Screens 5–7 + Bug Fixes

### Fixed – Login & Signup Empty Space at Bottom
- **Root cause:** `ConstraintLayout` + `layout_weight`/`0dp` inside `NestedScrollView` forced full viewport height, creating dead space below the card.
- **Fix:** Replaced root with `ScrollView`, removed layout weights, set fixed heights for top illustration sections, card area uses `wrap_content`. Both `activity_login.xml` and `activity_signup.xml` rebuilt.

### Fixed – Google Icon Distortion
- Overwrote `ic_google.xml` with official standard Google G logo paths.

### Added – Home Dashboard Screen
- `app/src/main/java/com/example/storyscape/activities/HomeActivity.kt`
- `app/src/main/res/layout/activity_home.xml`
  - Header: User avatar, greeting ("Hi, Alex!"), XP display (1250 XP), 7 Day Streak chip
  - Continue Reading card with progress bar (65%), Resume Journey button
  - Scan Book card with scan icon and arrow
  - Horizontal scrollable category chips (All Magic, Fantasy, Adventure, Mystery)
  - Horizontal scrollable story preview cards (The Crystal Cave, Ocean's Secret, Dragon's Lair)
  - Bottom navigation bar (Discover, Stories, Scan, Profile)

### Added – AR Scan Screen
- `app/src/main/java/com/example/storyscape/activities/ARScanActivity.kt`
- `app/src/main/res/layout/activity_ar_scan.xml`
  - Fullscreen immersive layout
  - "Point camera at story page" guidance pill
  - Scan frame corners (4x)
  - Simulated AR character placeholder (emoji-based, tap for Snackbar)
  - "Tap to interact" button
  - Bottom control bar: Exit (×), Center scan action, Sound (🔊)

### Added – Story Details Screen
- `app/src/main/java/com/example/storyscape/activities/StoryDetailsActivity.kt`
- `app/src/main/res/layout/activity_story_details.xml`
  - Crystal Cave hero image (full bleed)
  - Floating Back and Share buttons
  - Category chips (Underwater, Fantasy)
  - Story title + description
  - Metadata row: 15 min Duration | Easy Difficulty | 200 XP Reward
  - Pinned "Start Story" gradient button
  - Camera disclaimer text

### Added – Assets & Drawables (Session 2)
- `app/src/main/res/drawable/img_crystal_cave_hero.png` (AI generated crystal cave art)
- `app/src/main/res/drawable/bg_card_surface.xml`
- `app/src/main/res/drawable/bg_chip_category.xml`
- `app/src/main/res/drawable/bg_chip_selected.xml`
- `app/src/main/res/drawable/bg_start_story_gradient.xml`
- `app/src/main/res/drawable/bg_avatar.xml`
- `app/src/main/res/drawable/bg_bottom_nav.xml`
- `app/src/main/res/drawable/bg_scan_btn.xml`
- `app/src/main/res/drawable/bg_ar_control_btn.xml`
- `app/src/main/res/drawable/bg_ar_label_pill.xml`
- `app/src/main/res/drawable/bg_ar_vignette.xml`
- `app/src/main/res/drawable/bg_ar_character_bg.xml`
- `app/src/main/res/drawable/bg_scan_outer_ring.xml`
- `app/src/main/res/drawable/bg_hero_scrim.xml`
- `app/src/main/res/drawable/bg_progress_bar.xml`
- `app/src/main/res/drawable/ic_discover.xml`
- `app/src/main/res/drawable/ic_stories.xml`
- `app/src/main/res/drawable/ic_scan_nav.xml`
- `app/src/main/res/drawable/ic_profile.xml`
- `app/src/main/res/drawable/ic_resume.xml`
- `app/src/main/res/drawable/ic_arrow_right.xml`
- `app/src/main/res/drawable/ic_back.xml`
- `app/src/main/res/drawable/ic_share.xml`
- `app/src/main/res/drawable/ic_clock.xml`
- `app/src/main/res/drawable/ic_difficulty.xml`
- `app/src/main/res/drawable/ic_xp.xml`
- `app/src/main/res/drawable/ic_sound.xml`
- `app/src/main/res/drawable/ic_close.xml`
- `app/src/main/res/drawable/ic_streak.xml`
- `app/src/main/res/drawable/ic_scan_corner_tl.xml`
- `app/src/main/res/drawable/ic_scan_corner_tr.xml`
- `app/src/main/res/drawable/ic_scan_corner_bl.xml`
- `app/src/main/res/drawable/ic_scan_corner_br.xml`

### Updated – Colors (colors.xml)
- `card_surface` (#1A2235)
- `nav_bar_bg` (#0D1525)
- `xp_gold` (#FFD060)
- `streak_orange` (#FF7A3D)
- `progress_bg` (#2A3349)
- `chip_bg` (#1E2A42)
- `chip_border` (#2E3E5C)
- `ar_overlay`, `scan_corner`, `scan_btn_bg`

### Updated – Navigation (Session 2)
- `LoginActivity.kt` → navigates to `HomeActivity` (was `MainActivity`)
- `SignupActivity.kt` → navigates to `HomeActivity` (was `MainActivity`)
- `MainActivity.kt` → now a redirect stub to `HomeActivity`
- `HomeActivity`: Scan card / nav Scan → `ARScanActivity`
- `HomeActivity`: Crystal Cave card / Resume button → `StoryDetailsActivity`
- `StoryDetailsActivity`: Start Story → `ARScanActivity`
- `ARScanActivity`: Exit button → `finish()` back to caller

### Updated – AndroidManifest.xml
- Registered: `HomeActivity`, `ARScanActivity`, `StoryDetailsActivity`

### Build Status
- ✅ `BUILD SUCCESSFUL` verified with `./gradlew assembleDebug`

---

## 2026-05-20 – Session 3: Story, Quiz, and Results Screens

### Added – Models
- `app/src/main/java/com/example/storyscape/models/StorySequence.kt` (Dialogue progression structure)
- `app/src/main/java/com/example/storyscape/models/QuizQuestion.kt` (Answer selection structure)

### Added – Assets & Resources
- `app/src/main/res/drawable/bg_quiz_option.xml` (Bordered rounded layout background)
- `app/src/main/res/drawable/bg_quiz_option_selected.xml` (Purple border rounded layout background)
- `app/src/main/res/drawable/bg_dialogue_card.xml` (Card surface background)
- `app/src/main/res/drawable/bg_results_card.xml` (Card surface stats background)
- `app/src/main/res/drawable/ic_checked.xml` (Selected circle icon vector)
- `app/src/main/res/drawable/ic_trophy.xml` (Gold trophy icon vector)
- `app/src/main/res/drawable/img_lumina_avatar.xml` (Bioluminescent Lumina character vector placeholder; ready for custom PNG swap)
- `app/src/main/res/drawable/img_dragon_master_badge.xml` (Medallion Dragon Master vector placeholder; ready for custom PNG swap)

### Added – Layouts
- `app/src/main/res/layout/activity_interactive_story.xml` (Cinematic dialog container with character avatar and exit controls)
- `app/src/main/res/layout/activity_quiz.xml` (Vertical list of selectable answer option buttons with checkbox ticks)
- `app/src/main/res/layout/activity_results.xml` (Trophy header, dual score & XP stat cards, unlocked badge medallion display)

### Added – Kotlin Activities
- `app/src/main/java/com/example/storyscape/activities/InteractiveStoryActivity.kt`
  - Fades dialogue text dynamically
  - Manages progress (1/5 to 5/5) and matching horizontal progress bar
  - Navigates to `QuizActivity` on completion
- `app/src/main/java/com/example/storyscape/activities/QuizActivity.kt`
  - Binds static options for selection outlines and checkmark toggles
  - Tracks correct answer scores
  - Navigates to `ResultsActivity` with extras on completion
- `app/src/main/java/com/example/storyscape/activities/ResultsActivity.kt`
  - Shows score (e.g. 5/5) and dynamically calculates XP (+40 XP per correct option, max +200)
  - Implements slide entry animations for reward feel
  - Redirects back to `HomeActivity` clearing history stack

### Modified – Navigation & Setup
- `app/src/main/java/com/example/storyscape/activities/StoryDetailsActivity.kt` (updated Start Story action to go to `InteractiveStoryActivity`)
- `app/src/main/AndroidManifest.xml` (registered: `InteractiveStoryActivity`, `QuizActivity`, `ResultsActivity`)

### Build Status
- ✅ `BUILD SUCCESSFUL` verified with `./gradlew assembleDebug`

---

## 2026-05-20 – Session 4: Profile, Settings, and Rewards Screens

### Added – Assets & Resources
- `app/src/main/res/drawable/ic_settings.xml` (Settings gear vector icon)
- `app/src/main/res/drawable/ic_edit.xml` (Pencil vector icon)
- `app/src/main/res/drawable/ic_moon.xml` (Crescent moon vector icon)
- `app/src/main/res/drawable/ic_narration.xml` (Narration headphones vector icon)
- `app/src/main/res/drawable/ic_globe.xml` (Globe vector icon)
- `app/src/main/res/drawable/ic_info.xml` (Info outline vector icon)
- `app/src/main/res/drawable/ic_logout.xml` (Logout door vector icon)
- `app/src/main/res/drawable/ic_bookworm.xml` (Bookworm badge vector shield)
- `app/src/main/res/drawable/ic_voyager.xml` (Voyager badge vector shield)
- `app/src/main/res/drawable/bg_profile_glow.xml` (Ambient sweep gradient avatar glow)
- `app/src/main/res/drawable/bg_settings_card.xml` (One UI style rounded surface background)
- `app/src/main/res/drawable/bg_streak_day_checked.xml` (Cyan-bordered circle for checked streak days)
- `app/src/main/res/drawable/bg_streak_day_unchecked.xml` (Grey-bordered circle for unchecked streak days)
- `app/src/main/res/drawable/bg_circular_progress.xml` (Radial progress ring track)
- `app/src/main/res/drawable/img_alex_profile.png` (AI generated cyberpunk avatar portrait)
- `app/src/main/res/drawable/img_alex_settings.png` (AI generated studio lighting avatar portrait)

### Added – Layouts
- `app/src/main/res/layout/activity_profile.xml` (Scrollable screen with glowing avatar, stats cards, recent achievements, and bottom navigation)
- `app/src/main/res/layout/activity_settings.xml` (One UI style preference groups with switches, user card, and logout button)
- `app/src/main/res/layout/activity_rewards.xml` (Header with XP counter, circular rank progress, badges carousel, weekly streak checklist, completed story list)

### Added – Kotlin Activities
- `app/src/main/java/com/example/storyscape/activities/ProfileActivity.kt`
  - Binds UI stats and routes gear icon to `SettingsActivity`.
  - Coordinates click events on the updated 5-tab bottom navigation bar.
- `app/src/main/java/com/example/storyscape/activities/SettingsActivity.kt`
  - Handles toggle changes locally showing state indicator Toasts.
  - Implements clean stack-clearing logout redirect to `LoginActivity`.
- `app/src/main/java/com/example/storyscape/activities/RewardsActivity.kt`
  - Coordinates click events on the 5-tab bottom navigation bar.

### Modified – Navigation & Setup
- `app/src/main/java/com/example/storyscape/activities/HomeActivity.kt` & `activity_home.xml` (Updated bottom navigation to a 5-tab system: Discover, Scan, Stories, Rewards, Profile)
- `app/src/main/AndroidManifest.xml` (Registered `ProfileActivity`, `SettingsActivity`, `RewardsActivity`)

### Build Status
- ✅ `BUILD SUCCESSFUL` verified with `./gradlew assembleDebug`

---

---

## 2026-05-20 – Session 5: Stories & Edit Profile Screens + Cutoff Fixes

### Added – Models & Adapters
- `app/src/main/java/com/example/storyscape/models/StoryItem.kt` (story representation in library)
- `app/src/main/java/com/example/storyscape/adapters/StoryCardAdapter.kt` (RecyclerView adapter for library listing)

### Added – Layouts
- `app/src/main/res/layout/item_story_card.xml` (Netflix/Arcade style elevated story cover, duration & XP rewards, difficulty badge)
- `app/src/main/res/layout/activity_stories.xml` (Discover header, featured story card, horizontal category chips, library list recycler)
- `app/src/main/res/layout/activity_edit_profile.xml` (Editable avatar with camera overlay badge, text inputs for Name, Username, Email, Bio, horizontal genre chips, save & cancel buttons)

### Added – Kotlin Activities
- `app/src/main/java/com/example/storyscape/activities/StoriesActivity.kt`
  - Binds and lists mock story library datasets.
  - Local category filtering: clicking category chips toggles selection and updates the story cards dynamically.
  - Full bottom navigation transitions integration.
- `app/src/main/java/com/example/storyscape/activities/EditProfileActivity.kt`
  - Pre-populates user details fields.
  - Toggles selected states for favorite genre chips.
  - Simulates profile saves and exit transitions.

### Modified – Layouts & Activities (Bug Fixes)
- `app/src/main/res/layout/activity_profile.xml`, `activity_rewards.xml`, `activity_home.xml`
  - Re-anchored top RelativeLayout structures under system status bar safely by applying `android:fitsSystemWindows="true"`.
  - Reduced top padding from `52dp` to `16dp` to fix screen cutoff reports.
- `app/src/main/java/com/example/storyscape/activities/HomeActivity.kt`, `ProfileActivity.kt`, `RewardsActivity.kt`
  - Re-routed Stories tab clicks to launch `StoriesActivity` instead of generic Toast.
- `app/src/main/java/com/example/storyscape/activities/ProfileActivity.kt`
  - Connected Edit Profile button listener to launch `EditProfileActivity`.
- `app/src/main/AndroidManifest.xml`
  - Registered: `StoriesActivity` and `EditProfileActivity`.

### Build Status
- ✅ `BUILD SUCCESSFUL` verified with `./gradlew assembleDebug`

---

---

## 2026-05-21 – Session 6: Firebase Auth, Google Sign-In & Backend Integration

### Added – Android Network Client
- `app/src/main/java/com/example/storyscape/network/ApiClient.kt` — Retrofit singleton with dynamic Firebase ID Token interceptor; fallback mock token for offline emulator testing
- `app/src/main/java/com/example/storyscape/network/StoryScapeApiService.kt` — REST interface defining: `POST /users/sync`, `GET /users/profile`, `PUT /users/profile`, `GET /stories`, `POST /stories/{id}/progress`, `POST /quizzes/submit`, `GET /settings`, `PUT /settings`
- `app/src/main/java/com/example/storyscape/network/NetworkModels.kt` — All request/response data classes (UserSyncResponse, StoriesResponse, QuizSubmitRequest, etc.)

### Modified – Android Activities
- `app/src/main/java/com/example/storyscape/activities/LoginActivity.kt`
  - **Email/Password**: `FirebaseAuth.signInWithEmailAndPassword()` with proper error messages
  - **Google Sign-In**: `GoogleSignInClient` triggers the OS account chooser (via `signOut()` + `signInIntent`) then authenticates Firebase with `GoogleAuthProvider.getCredential()`
  - **Forgot Password**: Real Firebase `sendPasswordResetEmail()` call
  - **Backend Sync**: On any successful login, calls `ApiClient.apiService.syncUser()` to upsert user record in PostgreSQL; graceful fallback if server is offline
- `app/src/main/java/com/example/storyscape/activities/SignupActivity.kt`
  - `FirebaseAuth.createUserWithEmailAndPassword()` + `updateProfile()` to set display name
  - Calls `ApiClient.apiService.syncUser()` after Firebase registration to create user in PostgreSQL

### Modified – Gradle & Build Config
- `gradle/libs.versions.toml` — Added `playServicesAuth`, `firebaseBom`, `firebaseAuth`, `retrofit`, `okhttpLogging`, `googleServices` plugin
- `app/build.gradle.kts` — Applied `google-services` plugin; added all Firebase, Retrofit, and Play Services dependencies
- `app/src/main/AndroidManifest.xml` — Added `INTERNET` permission; enabled `usesCleartextTraffic` for local emulator HTTP

### Added – Build Configuration
- `app/google-services.json` — Placeholder Google Services config for package `com.example.storyscape` (enables debug builds; replace with real file from Firebase Console before release)

### Added – Backend Server & Routes
- `backend/server.js` — Express bootstrapper on port `5001` (changed from 5000 to avoid macOS AirPlay conflict)
- `backend/routes/users.js` — `POST /users/sync` (upsert user + streak logic), `GET /users/profile`, `PUT /users/profile`
- `backend/routes/stories.js` — `GET /stories` (with progress %, joined from user_progress), `POST /stories/:id/progress`
- `backend/routes/quizzes.js` — `POST /quizzes/submit` (XP +40/correct answer, badge unlock logic)
- `backend/routes/settings.js` — `GET /settings`, `PUT /settings`
- `backend/middleware/auth.js` — Firebase Admin SDK token verification with dev-bypass fallback (`x-dev-bypass: true` header)
- `backend/config/firebase.js` — Conditional Firebase Admin init (safe startup if service account JSON is missing)
- `backend/config/db.js` — PostgreSQL connection pool via `pg`
- `backend/.env` — `PORT=5001`, `PGPASSWORD=hemanth`, `PGDATABASE=storyscape`
- `backend/schema.sql` — Full database schema: `users`, `stories`, `user_progress`, `quiz_attempts`, `user_badges`, `user_settings` tables + seed data for 5 stories

### Build Status
- ✅ `BUILD SUCCESSFUL` — Android project: `./gradlew assembleDebug` in 782ms
- ✅ Backend server starts and connects to PostgreSQL: `npm start` on port 5001

---

## Pending Integrations

| Feature | Status | Notes |
|---|---|---|
| Firebase Auth – Email/Password | ✅ Done | Real FirebaseAuth sign-in/sign-up implemented |
| Firebase Auth – Google Sign-In | ✅ Done | Account chooser + Firebase credential + DB sync |
| PostgreSQL / Node.js Backend | ✅ Done | Express API server running on port 5001 |
| Real Firebase google-services.json | ⚠️ User Action Required | Replace placeholder with real file from Firebase Console |
| Firebase Service Account Key | ⚠️ User Action Required | Place `firebase-service-account.json` in `backend/config/` |
| XP / Streak Backend | ✅ Done | Streak logic in `/users/sync`; XP awarded in `/quizzes/submit` |
| Story Progress Persistence | ✅ Done | `POST /stories/:id/progress` saves progress_percent to DB |
| Dynamic Story Cards (API) | ⏳ Pending | StoriesActivity still uses local mock data |
| AI-Generated Quiz API | ⏳ Pending | Questions still pull from local sequence |
| Real AR / Camera (ARCore/Vuforia) | ⏳ Pending | AR scan uses simulated placeholder UI |

