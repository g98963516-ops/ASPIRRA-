-- ASPIRRA Initial PostgreSQL Schema & Row Level Security (RLS)
-- Apply via Supabase SQL Editor or Supabase CLI migrations.
-- NEVER expose the Supabase service_role key in the Android client.

create extension if not exists "pgcrypto";

-- 1. User Profiles (minimal personal data: no phone, address, or DOB)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default 'Aspirant' check (char_length(display_name) <= 80),
  student_class text not null default 'CLASS_11',
  exam_type text not null default 'BOTH',
  target_year text not null default '2027',
  study_mode text not null default 'SELF_STUDY',
  institute text not null default 'PRIVATE',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- 2. Academic Profiles (extended preferences)
create table if not exists public.academic_profiles (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null unique references auth.users(id) on delete cascade,
  daily_goal_minutes integer not null default 240 check (daily_goal_minutes between 30 and 960),
  focus_duration_minutes integer not null default 45 check (focus_duration_minutes between 5 and 180),
  break_duration_minutes integer not null default 10 check (break_duration_minutes between 1 and 60),
  updated_at timestamptz not null default now()
);

-- 3. Exam Targets
create table if not exists public.exam_targets (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  exam_type text not null check (exam_type in ('JEE_MAIN', 'JEE_ADVANCED', 'BOTH')),
  target_date_epoch_day bigint not null,
  is_estimated boolean not null default true,
  notes text not null default '',
  updated_at timestamptz not null default now()
);
create index if not exists idx_exam_targets_user on public.exam_targets(user_id);

-- 4. Study Tasks (Planner, Homework, Backlog)
create table if not exists public.study_tasks (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  subject text not null default 'PHYSICS',
  kind text not null check (kind in ('PLANNER', 'HOMEWORK', 'BACKLOG')),
  priority text not null check (priority in ('HIGH', 'MEDIUM', 'LOW')),
  scheduled_date_epoch_day bigint not null,
  allocated_minutes integer not null default 60 check (allocated_minutes between 5 and 600),
  is_completed boolean not null default false,
  notes text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
create index if not exists idx_study_tasks_user_date on public.study_tasks(user_id, scheduled_date_epoch_day);

-- 5. Study Sessions (Focus Studio)
create table if not exists public.study_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  subject text not null,
  mode text not null check (mode in ('FOCUS', 'STOPWATCH', 'BREAK')),
  duration_seconds integer not null check (duration_seconds >= 0),
  date_epoch_day bigint not null,
  created_at timestamptz not null default now()
);
create index if not exists idx_study_sessions_user_day on public.study_sessions(user_id, date_epoch_day);

-- 6. Syllabus Progress
create table if not exists public.syllabus_progress (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  subject text not null,
  chapter_name text not null,
  completed_topics integer not null default 0 check (completed_topics >= 0),
  total_topics integer not null default 4 check (total_topics > 0),
  status text not null check (status in ('NOT_STARTED', 'IN_PROGRESS', 'COMPLETED')),
  updated_at timestamptz not null default now()
);
create index if not exists idx_syllabus_user_subject on public.syllabus_progress(user_id, subject);

-- 7. Test Records (Private by default)
create table if not exists public.test_records (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  exam_type text not null check (exam_type in ('JEE_MAIN', 'JEE_ADVANCED')),
  test_date_epoch_day bigint not null,
  physics_marks numeric not null default 0,
  chemistry_marks numeric not null default 0,
  math_marks numeric not null default 0,
  attempted integer not null default 0 check (attempted >= 0),
  correct_count integer not null default 0 check (correct_count >= 0),
  incorrect_count integer not null default 0 check (incorrect_count >= 0),
  is_private boolean not null default true,
  updated_at timestamptz not null default now()
);
create index if not exists idx_test_records_user_date on public.test_records(user_id, test_date_epoch_day);

-- 8. Test Subject Scores (normalized detail option)
create table if not exists public.test_subject_scores (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  test_id uuid not null references public.test_records(id) on delete cascade,
  subject text not null,
  marks numeric not null default 0,
  max_marks numeric not null default 100 check (max_marks > 0)
);

-- 9. Error Records
create table if not exists public.error_records (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  subject text not null,
  chapter_name text not null,
  category text not null check (category in ('CONCEPTUAL', 'CALCULATION', 'SILLY', 'REPEATED')),
  summary text not null,
  correction_note text not null default '',
  is_resolved boolean not null default false,
  repeat_count integer not null default 1 check (repeat_count >= 1),
  updated_at timestamptz not null default now()
);

-- 10. Revision Records
create table if not exists public.revision_records (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  subject text not null,
  chapter_name text not null,
  scheduled_date_epoch_day bigint not null,
  cycle_number integer not null default 1 check (cycle_number >= 1),
  is_completed boolean not null default false,
  updated_at timestamptz not null default now()
);

-- 11. Habit Records & Completions
create table if not exists public.habit_records (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  target_days_per_week integer not null default 7 check (target_days_per_week between 1 and 7),
  created_at timestamptz not null default now()
);

create table if not exists public.habit_completions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  habit_id uuid not null references public.habit_records(id) on delete cascade,
  date_epoch_day bigint not null,
  unique (habit_id, date_epoch_day)
);

-- 12. Study Goals
create table if not exists public.study_goals (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  scope text not null check (scope in ('DAILY', 'WEEKLY', 'LONG_TERM')),
  target_value integer not null default 1 check (target_value >= 1),
  current_value integer not null default 0 check (current_value >= 0),
  is_completed boolean not null default false,
  updated_at timestamptz not null default now()
);

-- 13. Personal Notes & Resources
create table if not exists public.personal_notes (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  subject text not null,
  chapter_name text not null,
  title text not null,
  content text not null default '',
  resource_type text not null default 'NOTE',
  link_url text not null default '',
  updated_at timestamptz not null default now()
);

-- 14. Private Mood Check-ins & Journals (Relief & Reset Space)
create table if not exists public.mood_entries (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  mood text not null,
  note text not null default '',
  created_at timestamptz not null default now()
);

create table if not exists public.journal_entries (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  prompt text not null default '',
  body text not null,
  is_private boolean not null default true,
  created_at timestamptz not null default now()
);

-- 15. User Preferences & Notifications
create table if not exists public.user_preferences (
  user_id uuid primary key references auth.users(id) on delete cascade,
  theme_mode text not null default 'DARK',
  reduced_motion boolean not null default false,
  reminders_json jsonb not null default '{}'::jsonb,
  updated_at timestamptz not null default now()
);

create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  category text not null,
  title text not null,
  message text not null,
  is_read boolean not null default false,
  created_at timestamptz not null default now()
);

-- 16. Feedback & Optional Moderated Review Submissions
create table if not exists public.feedback_submissions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid references auth.users(id) on delete set null,
  category text not null,
  message text not null check (char_length(message) between 5 and 2000),
  created_at timestamptz not null default now()
);

create table if not exists public.review_submissions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  body text not null check (char_length(body) between 10 and 1000),
  approved_by_moderator boolean not null default false,
  created_at timestamptz not null default now()
);

-- =====================================================================
-- ROW LEVEL SECURITY (RLS) — ZERO TRUST OWNERSHIP ENFORCEMENT
-- =====================================================================

do $$
declare
  tbl text;
begin
  foreach tbl in array array[
    'academic_profiles','exam_targets','study_tasks','study_sessions',
    'syllabus_progress','test_records','test_subject_scores','error_records',
    'revision_records','habit_records','habit_completions','study_goals',
    'personal_notes','mood_entries','journal_entries','user_preferences','notifications'
  ]
  loop
    execute format('alter table public.%I enable row level security;', tbl);
    execute format('drop policy if exists %I_owner_all on public.%I;', tbl, tbl);
    execute format(
      'create policy %I_owner_all on public.%I for all using (auth.uid() = user_id) with check (auth.uid() = user_id);',
      tbl, tbl
    );
  end loop;
end $$;

alter table public.profiles enable row level security;
drop policy if exists profiles_owner_all on public.profiles;
create policy profiles_owner_all on public.profiles
  for all using (auth.uid() = id) with check (auth.uid() = id);

alter table public.feedback_submissions enable row level security;
drop policy if exists feedback_insert_auth on public.feedback_submissions;
create policy feedback_insert_auth on public.feedback_submissions
  for insert with check (auth.uid() = user_id or user_id is null);

alter table public.review_submissions enable row level security;
drop policy if exists reviews_owner_rw on public.review_submissions;
create policy reviews_owner_rw on public.review_submissions
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id and approved_by_moderator = false);
drop policy if exists reviews_public_approved_read on public.review_submissions;
create policy reviews_public_approved_read on public.review_submissions
  for select using (approved_by_moderator = true);
