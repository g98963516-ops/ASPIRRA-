-- ASPIRRA JEE Examination Engine — Migration 004
-- Adds exact PYQ date/shift metadata, diagram image/vector fields, content error flag,
-- and a question-bank readiness coverage view (never exposes answer keys to students).

alter table public.questions add column if not exists pyq_year text not null default '';
alter table public.questions add column if not exists pyq_session text not null default '';
alter table public.questions add column if not exists pyq_paper integer not null default 0;
alter table public.questions add column if not exists pyq_date text not null default '';
alter table public.questions add column if not exists pyq_shift text not null default '';
alter table public.questions add column if not exists diagram_vector_key text not null default '';
alter table public.questions add column if not exists content_error_flag boolean not null default false;

create index if not exists idx_questions_pyq_meta on public.questions(exam_type, pyq_year, pyq_session, pyq_paper);
create index if not exists idx_questions_readiness on public.questions(subject, format, verification_status, is_published);

-- Admin-friendly coverage view (no answer keys exposed)
create or replace view public.exam_question_bank_coverage as
select
  subject,
  format,
  content_kind,
  verification_status,
  is_published,
  count(*) as question_count
from public.questions
where char_length(trim(statement)) > 0
  and content_error_flag = false
group by subject, format, content_kind, verification_status, is_published;
