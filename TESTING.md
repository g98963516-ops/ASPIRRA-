# Testing Strategy & Status — ASPIRRA

## Verification Performed in This Environment
- Kotlin/Jetpack Compose compilation verified via Gradle build (`compile_applet` — passed with zero errors).
- Full local JVM & Robolectric test suite executed via `./gradlew :app:testDebugUnitTest` — **17/17 tests passed, 0 failures, 0 errors, 0 skipped**:
  - `ExamEngineTest` (8/8 passed): JEE Main 54-unit syllabus completeness, 75/25 (20 MCQ + 5 Numerical) blueprint structure, JEE Main +4/−1/0 scoring, JEE Advanced multi-correct partial marking & matching scoring, strict chapter-only filtering with no duplicates, tamper-resistant monotonic timer check, empty Improvement analytics honesty, and zero unlicensed PYQs / unique question IDs.
  - `DateUtilsTest` (4/4 passed): ISO date round-trip, month grid alignment, syllabus catalog unstarted check, timer formatting.
  - `ErrorAnalyticsTest` (3/3 passed): error counts/subject/category/status grouping, empty list zeroes, Hindi/Devanagari fallback font detection.
  - `ExampleRobolectricTest` (1/1 passed): context string lookup.
  - `ExampleUnitTest` (1/1 passed): sanity check.

## Not Executed in Container (No Emulator / Live Supabase Project)
- Live Android emulator UI walkthroughs, CBT lifecycle backgrounding/resume on device, touch/swipe gesture physics, and 60 FPS frame-timing profiling on Android 13 or smaller physical screens (no ADB/emulator available in build container).
- Room `MIGRATION_1_2` and `MIGRATION_2_3` runtime upgrade test on pre-populated v1/v2 SQLite files.
- Live end-to-end Supabase Auth signup/login, two-account RLS tests, server-side answer-key isolation, admin `app_metadata.role = 'admin'` gating, and server-side AI question generation Edge Function deployment (`supabase/functions/generate-practice-question/index.ts`). Apply `001`, `002`, and `003` SQL migrations and configure AI Studio Secrets to enable cloud mode.

## Recommended Manual QA Checklist
1. Open Welcome -> Enter Offline Workspace -> Complete 4-step Onboarding.
2. Add tasks in Planner, Homework, and Backlog; toggle completion and verify Overview ring updates.
3. From Study Hub, swipe horizontally across Planner -> Calendar -> Homework -> Backlog -> Error Notebooks transition page (and verify back returns cleanly).
4. Open Physics (Blue), Chemistry (Green), and Mathematics (Purple) Error Notebooks; create, edit, filter, search, swipe/turn pages, mark Reviewed/Resolved, increment repeat count, delete an entry, and confirm Error Analytics updates from real data.
5. Paste mixed English and Hindi (Devanagari) text into an error record and verify readable fallback rendering.
6. Update chapter topic counts in Syllabus Tracker and flag a chapter for revision.
7. Log a JEE Main test record and verify Analytics trend chart + subject comparison render.
8. Run Focus Studio timer, background the app briefly, return, verify elapsed time stays accurate, save session.
9. Switch Dark / Light / System themes and toggle Reduced Motion (in-app and Android Developer Options Animator scale) to confirm graceful motion fallbacks.
10. Configure Supabase Secrets, register two test accounts, apply migrations `001` and `002`, and verify RLS isolates all records between them.
