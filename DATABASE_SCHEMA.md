# Database Schema — ASPIRRA

## Remote Backend (Supabase PostgreSQL)
See full migration SQL in `supabase/migrations/001_initial_schema.sql`, `supabase/migrations/002_error_notebook_upgrade.sql`, and `supabase/migrations/003_jee_exam_engine.sql` (plus secure backend Edge Function scaffold `supabase/functions/generate-practice-question/index.ts`).

Tables (Core + JEE Examination Engine):
- `profiles`, `academic_profiles`, `exam_targets`, `study_tasks`, `study_sessions`, `syllabus_progress`
- `test_records`, `test_subject_scores`, `error_records` (`topic_name`, `question_ref`, `student_mistake`, `revision_suggestion`, `revision_status`)
- `revision_records`, `habit_records`, `habit_completions`, `study_goals`, `personal_notes`, `mood_entries`, `journal_entries`, `user_preferences`, `notifications`, `feedback_submissions`, `review_submissions`
- **JEE Examination Engine (`003_jee_exam_engine.sql`)**: `syllabus_versions`, `subjects`, `chapters`, `topics`, `exam_blueprints`, `content_permissions`, `question_sources`, `questions`, `question_options`, `question_solutions` (RLS-isolated until post-submit), `test_sessions` (trusted deadline), `test_answers`, `test_results` (immutable to students), `performance_analytics`, `practice_sessions`, `error_notebook_entries`, `exam_audit_logs`

## Local Cache (Room Database: `aspirra_local.db`, Version 3)
Mirrors all student modules and the offline-capable JEE Examination Engine locally using parameterized DAOs and reactive `Flow<T>` queries. Explicit non-destructive migrations:
- `MIGRATION_1_2`: adds Error Notebook v2 columns and backfills `revisionStatus`.
- `MIGRATION_2_3`: creates `exam_syllabus_versions`, `exam_syllabus_chapters`, `exam_blueprints`, `exam_questions`, `exam_question_answers` (isolated from active CBT queries), `pyq_source_records`, `exam_sessions`, `exam_answers`, `exam_results`, and `exam_audit_logs` without altering or dropping any existing user records. Unsynced mutations made while authenticated with Supabase are recorded in `pending_sync`.
