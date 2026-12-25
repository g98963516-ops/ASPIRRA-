# ASPIRRA

**Your Preparation. Your Progress.**

ASPIRRA is a native Android (Kotlin + Jetpack Compose) JEE preparation and student productivity platform built with Material 3, fluid motion, dark & light themes, offline-first Room persistence, and optional Supabase Auth + PostgreSQL sync with Row Level Security.

## Founder
**Adhiraj** — Founder · Student · JEE Aspirant

## Core Modules Implemented
- **Public Experience**: Welcome, Login, Registration, Password Recovery, About ASPIRRA, Features, How It Works, Founder, Prewritten FAQ, Contact & Support, Privacy Policy, Terms & Conditions.
- **Onboarding**: Class (9–12, Dropper, Other), Exam (JEE Main, JEE Advanced, Both), Target Year (2027–2031 / Custom), Study Mode, Coaching Institute (optional, completely independent), Estimated/Custom Exam Target Dates.
- **Command Centre (Overview)**: Personalized greeting, live local time, exam countdown cards, daily completion ring, study time vs daily goal, homework & backlog stats, syllabus breakdown, revision reminders, recent test snapshot, quick actions, sync status pill.
- **Study Hub**: Smart Study Planner (daily/weekly), Monthly Calendar with agenda, Homework Manager, Backlog Manager.
- **Syllabus Tracker**: Pre-seeded Physics, Chemistry, and Mathematics JEE chapters with topic-level steppers and revision flags.
- **Revision Engine**: Spaced revision scheduling, cycle tracking, completion history.
- **Error Notebook**: Conceptual gaps, calculation errors, silly mistakes, repeated-error counter, correction notes, resolve toggle.
- **Notes & Resources**: Chapter-wise personal notes, formula sheets, safe HTTPS resource links, search and subject filtering.
- **Tests & Performance Analytics**: Manual JEE Main / Advanced score logger, private-by-default badge, animated trend chart, subject comparison bars, accuracy calculator.
- **Focus Studio**: Background-safe Pomodoro timer, stopwatch, break tracker, subject selection, session history.
- **Habits & Goals**: Daily habit tracker with gentle streak tracking and daily/weekly/long-term goal progress bars.
- **Relief & Reset Space**: Private mood check-in, private journal with rotating prompts, 4-4-6 guided breathing animation, 5-4-3-2-1 grounding checklist.
- **Reports, Notifications & Settings**: Daily/weekly study reports with 7-day bar chart, granular notification toggles with runtime permission prompt, Dark/Light/System theme switching, Reduced Motion toggle, JSON data export, sign out, and full local data deletion.

## Setup (Optional Cloud Sync via Supabase)
1. Create a Supabase project and execute `supabase/migrations/001_initial_schema.sql`.
2. In AI Studio **Secrets**, set:
   - `SUPABASE_URL=https://<your-project>.supabase.co`
   - `SUPABASE_ANON_KEY=<your-publishable-anon-key>`
3. Never add a `service_role` key to the Android app or `.env`.
4. Without Supabase keys configured, ASPIRRA runs smoothly in **Offline Workspace** mode using local Room storage.
