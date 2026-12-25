-- ASPIRRA v2 Migration: Enhanced Error Notebook fields
-- Non-destructive ALTER TABLE migration preserving all existing rows & RLS policies.

alter table public.error_records
  add column if not exists topic_name text not null default '',
  add column if not exists question_ref text not null default '',
  add column if not exists student_mistake text not null default '',
  add column if not exists revision_suggestion text not null default '',
  add column if not exists revision_status text not null default 'OPEN'
    check (revision_status in ('OPEN', 'REVIEWED', 'RESOLVED'));

update public.error_records
set revision_status = 'RESOLVED'
where is_resolved = true and revision_status = 'OPEN';
