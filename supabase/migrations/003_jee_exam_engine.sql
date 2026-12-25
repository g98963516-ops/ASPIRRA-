-- ASPIRRA JEE Examination Engine — Migration 003
-- Adds versioned syllabus, exam blueprints, question bank (answer keys isolated),
-- source-aware PYQ licensing metadata, CBT sessions, immutable results, and admin audit logs.
-- NEVER expose the Supabase service_role key in the Android client.

create extension if not exists "pgcrypto";

-- Helper: strict admin-role check via JWT app_metadata (never user_metadata or client flag)
create or replace function public.is_aspirra_admin()
returns boolean
language sql
stable
as $$
  select coalesce((auth.jwt() -> 'app_metadata' ->> 'role') = 'admin', false);
$$;

-- 1. Syllabus Versions
create table if not exists public.syllabus_versions (
  id text primary key,
  exam_type text not null check (exam_type in ('JEE_MAIN', 'JEE_ADVANCED')),
  version_code text not null,
  title text not null,
  official_source_url text not null check (official_source_url like 'https://%'),
  last_verified_date date not null,
  notes text not null default '',
  is_active boolean not null default true,
  updated_at timestamptz not null default now()
);

-- 2. Subjects
create table if not exists public.subjects (
  code text primary key check (code in ('PHYSICS', 'CHEMISTRY', 'MATHEMATICS')),
  display_name text not null,
  accent_hex text not null
);

-- 3. Chapters (versioned; Class 11/12 classification is internal only)
create table if not exists public.chapters (
  id text primary key,
  syllabus_version_id text not null references public.syllabus_versions(id) on delete restrict,
  exam_type text not null check (exam_type in ('JEE_MAIN', 'JEE_ADVANCED')),
  subject text not null references public.subjects(code),
  unit_number integer not null,
  unit_name text not null,
  chapter_name text not null,
  internal_class_level text not null check (internal_class_level in ('CLASS_11', 'CLASS_12', 'MIXED')),
  is_deleted_in_version boolean not null default false
);
create index if not exists idx_chapters_version_subject on public.chapters(syllabus_version_id, subject);

-- 4. Topics
create table if not exists public.topics (
  id text primary key,
  chapter_id text not null references public.chapters(id) on delete cascade,
  topic_name text not null
);

-- 5. Versioned Exam Blueprints
create table if not exists public.exam_blueprints (
  id text primary key,
  exam_type text not null check (exam_type in ('JEE_MAIN', 'JEE_ADVANCED')),
  exam_year text not null,
  paper_number integer not null check (paper_number in (1, 2)),
  title text not null,
  duration_minutes integer not null check (duration_minutes > 0),
  description text not null default '',
  is_official_pattern boolean not null default true,
  sections_json jsonb not null,
  syllabus_version_id text not null references public.syllabus_versions(id) on delete restrict,
  updated_at timestamptz not null default now()
);

-- 6. Content Permissions & Sources (copyright verification evidence)
create table if not exists public.content_permissions (
  id uuid primary key default gen_random_uuid(),
  source_name text not null,
  official_url text not null check (official_url like 'https://%'),
  permission_status text not null check (permission_status in ('ASPIRRA_ORIGINAL', 'LICENSED_CONFIRMED', 'OPEN_OFFICIAL_SOURCE_ONLY')),
  licence_evidence text not null default '',
  verified_by uuid references auth.users(id),
  verified_at timestamptz not null default now()
);

create table if not exists public.question_sources (
  id uuid primary key default gen_random_uuid(),
  permission_id uuid not null references public.content_permissions(id) on delete restrict,
  exam_type text not null check (exam_type in ('JEE_MAIN', 'JEE_ADVANCED')),
  exam_year text not null default '',
  session_label text not null default '',
  paper_number integer not null default 1,
  attribution text not null default '',
  original_url text not null check (original_url like 'https://%')
);

-- 7. Questions (safe metadata & statement ONLY — NO answer key here)
create table if not exists public.questions (
  id uuid primary key default gen_random_uuid(),
  syllabus_version_id text not null references public.syllabus_versions(id) on delete restrict,
  exam_type text not null check (exam_type in ('JEE_MAIN', 'JEE_ADVANCED', 'BOTH')),
  subject text not null references public.subjects(code),
  chapter_id text not null references public.chapters(id) on delete restrict,
  topic_name text not null,
  internal_class_level text not null check (internal_class_level in ('CLASS_11', 'CLASS_12', 'MIXED')),
  difficulty text not null check (difficulty in ('EASY', 'MEDIUM', 'HARD')),
  format text not null check (format in ('SINGLE_CORRECT', 'MULTIPLE_CORRECT', 'NUMERICAL', 'MATCHING')),
  statement text not null,
  matching_left_json jsonb not null default '[]'::jsonb,
  matching_right_json jsonb not null default '[]'::jsonb,
  diagram_url text not null default '',
  positive_marks numeric not null default 4,
  negative_marks numeric not null default -1,
  partial_marking_rule text not null default 'NONE',
  unattempted_marks numeric not null default 0,
  answer_validation_rule text not null default 'EXACT',
  content_kind text not null check (content_kind in ('ORIGINAL_PRACTICE', 'AI_GENERATED_PRACTICE', 'LICENSED_PYQ')),
  source_id uuid references public.question_sources(id),
  verification_status text not null default 'DRAFT' check (verification_status in ('DRAFT', 'VERIFIED', 'REJECTED')),
  is_published boolean not null default false,
  updated_at timestamptz not null default now()
);
create index if not exists idx_questions_filter on public.questions(subject, chapter_id, exam_type, is_published);

-- 8. Question Options (no correctness flag in this client-readable table!)
create table if not exists public.question_options (
  id uuid primary key default gen_random_uuid(),
  question_id uuid not null references public.questions(id) on delete cascade,
  option_key text not null,
  option_text text not null,
  unique (question_id, option_key)
);

-- 9. Question Solutions & Answer Keys (STRICTLY isolated from active test clients)
create table if not exists public.question_solutions (
  question_id uuid primary key references public.questions(id) on delete cascade,
  correct_answer text not null,
  numerical_value double precision,
  numerical_tolerance double precision not null default 0,
  solution_text text not null,
  verified_by uuid references auth.users(id),
  verified_at timestamptz not null default now()
);

-- 10. Private Exam Sessions (trusted server-side deadline)
create table if not exists public.test_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  exam_type text not null check (exam_type in ('JEE_MAIN', 'JEE_ADVANCED')),
  mode text not null,
  blueprint_id text not null references public.exam_blueprints(id),
  syllabus_version_id text not null references public.syllabus_versions(id),
  paper_number integer not null default 1,
  paired_session_id uuid,
  selected_subjects jsonb not null default '[]'::jsonb,
  selected_chapters jsonb not null default '[]'::jsonb,
  question_ids jsonb not null default '[]'::jsonb,
  duration_seconds bigint not null check (duration_seconds > 0),
  started_at timestamptz not null default now(),
  deadline_at timestamptz not null,
  submitted_at timestamptz,
  current_question_index integer not null default 0,
  status text not null default 'IN_PROGRESS' check (status in ('IN_PROGRESS', 'SUBMITTED', 'AUTO_SUBMITTED')),
  updated_at timestamptz not null default now()
);
create index if not exists idx_test_sessions_user on public.test_sessions(user_id, status);

-- 11. Test Answers (no client write to is_correct / marks_awarded)
create table if not exists public.test_answers (
  session_id uuid not null references public.test_sessions(id) on delete cascade,
  question_id uuid not null references public.questions(id) on delete restrict,
  user_id uuid not null references auth.users(id) on delete cascade,
  response_text text not null default '',
  palette_state text not null default 'NOT_VISITED',
  time_spent_seconds bigint not null default 0 check (time_spent_seconds >= 0),
  is_correct boolean,
  marks_awarded numeric not null default 0,
  updated_at timestamptz not null default now(),
  primary key (session_id, question_id)
);

-- 12. Test Results (immutable to students after server grading)
create table if not exists public.test_results (
  session_id uuid primary key references public.test_sessions(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  total_score numeric not null,
  max_marks numeric not null,
  percentage numeric not null,
  accuracy numeric not null,
  correct_count integer not null,
  incorrect_count integer not null,
  unattempted_count integer not null,
  partial_count integer not null default 0,
  subject_breakdown_json jsonb not null,
  chapter_breakdown_json jsonb not null,
  topic_breakdown_json jsonb not null,
  submitted_at timestamptz not null default now(),
  auto_submitted boolean not null default false
);

-- 13. Performance Analytics & Practice Sessions & Error Notebook Sync
create table if not exists public.performance_analytics (
  user_id uuid not null references auth.users(id) on delete cascade,
  chapter_id text not null references public.chapters(id),
  attempts integer not null default 0,
  correct_count integer not null default 0,
  avg_time_seconds numeric not null default 0,
  updated_at timestamptz not null default now(),
  primary key (user_id, chapter_id)
);

create table if not exists public.practice_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  source_filter jsonb not null,
  created_at timestamptz not null default now()
);

create table if not exists public.error_notebook_entries (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  subject text not null references public.subjects(code),
  question_id uuid references public.questions(id),
  chapter_name text not null,
  topic_name text not null default '',
  student_response text not null default '',
  correct_answer text not null default '',
  verified_explanation text not null default '',
  error_classification text not null default 'UNCLASSIFIED',
  recommended_correction text not null default '',
  revision_status text not null default 'OPEN' check (revision_status in ('OPEN', 'REVIEWED', 'RESOLVED')),
  test_date date not null default current_date,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 14. Admin Audit Logs
create table if not exists public.exam_audit_logs (
  id uuid primary key default gen_random_uuid(),
  actor_id uuid not null references auth.users(id),
  action text not null,
  target_id text not null,
  summary text not null,
  created_at timestamptz not null default now()
);

-- ======================== ROW LEVEL SECURITY ========================
alter table public.syllabus_versions enable row level security;
alter table public.subjects enable row level security;
alter table public.chapters enable row level security;
alter table public.topics enable row level security;
alter table public.exam_blueprints enable row level security;
alter table public.content_permissions enable row level security;
alter table public.question_sources enable row level security;
alter table public.questions enable row level security;
alter table public.question_options enable row level security;
alter table public.question_solutions enable row level security;
alter table public.test_sessions enable row level security;
alter table public.test_answers enable row level security;
alter table public.test_results enable row level security;
alter table public.performance_analytics enable row level security;
alter table public.practice_sessions enable row level security;
alter table public.error_notebook_entries enable row level security;
alter table public.exam_audit_logs enable row level security;

-- Public-read reference catalogues; admin-only writes
create policy "read_syllabus_versions" on public.syllabus_versions for select using (true);
create policy "admin_write_syllabus_versions" on public.syllabus_versions for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

create policy "read_subjects" on public.subjects for select using (true);
create policy "admin_write_subjects" on public.subjects for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

create policy "read_chapters" on public.chapters for select using (true);
create policy "admin_write_chapters" on public.chapters for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

create policy "read_topics" on public.topics for select using (true);
create policy "admin_write_topics" on public.topics for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

create policy "read_blueprints" on public.exam_blueprints for select using (true);
create policy "admin_write_blueprints" on public.exam_blueprints for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

create policy "read_sources" on public.question_sources for select using (true);
create policy "admin_write_sources" on public.question_sources for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

create policy "admin_only_permissions" on public.content_permissions for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

-- Published verified questions & options readable by authenticated students; writes admin-only
create policy "read_published_questions" on public.questions for select using (is_published = true and verification_status = 'VERIFIED' or public.is_aspirra_admin());
create policy "admin_write_questions" on public.questions for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

create policy "read_published_options" on public.question_options for select using (
  exists (select 1 from public.questions q where q.id = question_id and ((q.is_published = true and q.verification_status = 'VERIFIED') or public.is_aspirra_admin()))
);
create policy "admin_write_options" on public.question_options for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

-- CRITICAL: Answer keys & solutions are NEVER readable until user has a SUBMITTED/AUTO_SUBMITTED session containing the question!
create policy "read_solutions_after_submit" on public.question_solutions for select using (
  public.is_aspirra_admin() or exists (
    select 1 from public.test_sessions s
    where s.user_id = auth.uid()
      and s.status in ('SUBMITTED', 'AUTO_SUBMITTED')
      and s.question_ids ? question_solutions.question_id::text
  )
);
create policy "admin_write_solutions" on public.question_solutions for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

-- User-owned private exam records
create policy "own_test_sessions" on public.test_sessions for all using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy "own_test_answers_select" on public.test_answers for select using (user_id = auth.uid());
create policy "own_test_answers_insert" on public.test_answers for insert with check (
  user_id = auth.uid() and exists (
    select 1 from public.test_sessions s where s.id = session_id and s.user_id = auth.uid() and s.status = 'IN_PROGRESS' and now() <= s.deadline_at
  )
);
create policy "own_test_answers_update" on public.test_answers for update using (
  user_id = auth.uid() and exists (
    select 1 from public.test_sessions s where s.id = session_id and s.user_id = auth.uid() and s.status = 'IN_PROGRESS' and now() <= s.deadline_at
  )
) with check (user_id = auth.uid());

-- Completed results are strictly read-only for students (written only by trusted backend grading function / service_role)
create policy "own_test_results_read" on public.test_results for select using (user_id = auth.uid());
create policy "own_performance_analytics_read" on public.performance_analytics for select using (user_id = auth.uid());
create policy "own_practice_sessions" on public.practice_sessions for all using (user_id = auth.uid()) with check (user_id = auth.uid());
create policy "own_error_notebook_entries" on public.error_notebook_entries for all using (user_id = auth.uid()) with check (user_id = auth.uid());

-- Audit logs strictly admin-only
create policy "admin_audit_logs" on public.exam_audit_logs for all using (public.is_aspirra_admin()) with check (public.is_aspirra_admin());

-- Default subjects seed
insert into public.subjects (code, display_name, accent_hex) values
  ('PHYSICS', 'Physics', '#3B82F6'),
  ('CHEMISTRY', 'Chemistry', '#10B981'),
  ('MATHEMATICS', 'Mathematics', '#8B5CF6')
on conflict (code) do nothing;
