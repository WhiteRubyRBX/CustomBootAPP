-- CustomBootAPP: initial platform schema
-- Free-tier friendly: database metadata and a private Storage bucket only.
-- No paid add-ons, compute upgrades, or external services are enabled.

create schema if not exists private;
revoke all on schema private from public;
grant usage on schema private to anon, authenticated;

create or replace function private.is_admin()
returns boolean
language sql
stable
set search_path = ''
as $$
  select coalesce(
    auth.jwt() -> 'app_metadata' ->> 'role' = 'admin',
    false
  );
$$;

revoke all on function private.is_admin() from public;
grant execute on function private.is_admin() to anon, authenticated;

create table public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  username text unique,
  display_name text,
  avatar_url text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint profiles_username_format check (
    username is null or username ~ '^[A-Za-z0-9_]{3,24}$'
  ),
  constraint profiles_display_name_length check (
    display_name is null or char_length(display_name) between 1 and 40
  )
);

create table public.publications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  description text not null default '',
  storage_path text not null unique,
  file_size_bytes bigint not null,
  duration_ms integer,
  width integer,
  height integer,
  fps numeric(7,3),
  frame_count integer,
  status text not null default 'draft',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  published_at timestamptz,
  constraint publications_title_length check (char_length(title) between 1 and 80),
  constraint publications_description_length check (char_length(description) <= 1200),
  constraint publications_file_size check (file_size_bytes between 1 and 52428800),
  constraint publications_duration_positive check (duration_ms is null or duration_ms > 0),
  constraint publications_dimensions_positive check (
    (width is null or width > 0) and (height is null or height > 0)
  ),
  constraint publications_fps_positive check (fps is null or fps > 0),
  constraint publications_frame_count_positive check (frame_count is null or frame_count > 0),
  constraint publications_status check (status in ('draft', 'published', 'hidden', 'removed')),
  constraint publications_storage_path_owner check (storage_path like user_id::text || '/%')
);

create index publications_user_created_idx on public.publications (user_id, created_at desc);
create index publications_public_feed_idx on public.publications (created_at desc) where status = 'published';

create table public.support_tickets (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  subject text not null,
  status text not null default 'open',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint support_subject_length check (char_length(subject) between 1 and 120),
  constraint support_ticket_status check (status in ('open', 'waiting_user', 'waiting_admin', 'resolved', 'closed'))
);

create index support_tickets_user_updated_idx on public.support_tickets (user_id, updated_at desc);

create table public.support_messages (
  id uuid primary key default gen_random_uuid(),
  ticket_id uuid not null references public.support_tickets(id) on delete cascade,
  sender_id uuid not null references auth.users(id) on delete cascade,
  body text not null,
  created_at timestamptz not null default now(),
  constraint support_message_body_length check (char_length(body) between 1 and 5000)
);

create index support_messages_ticket_created_idx on public.support_messages (ticket_id, created_at);

create table public.admin_audit_log (
  id bigint generated always as identity primary key,
  actor_id uuid references auth.users(id) on delete set null,
  action text not null,
  target_type text not null,
  target_id text,
  details jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

alter table public.profiles enable row level security;
alter table public.publications enable row level security;
alter table public.support_tickets enable row level security;
alter table public.support_messages enable row level security;
alter table public.admin_audit_log enable row level security;

grant select on public.profiles to anon, authenticated;
grant update (username, display_name, avatar_url) on public.profiles to authenticated;

grant select on public.publications to anon, authenticated;
grant insert, update, delete on public.publications to authenticated;

grant select, insert on public.support_tickets to authenticated;
grant update on public.support_tickets to authenticated;

grant select, insert on public.support_messages to authenticated;
grant select, insert on public.admin_audit_log to authenticated;

create policy "Profiles are publicly readable"
on public.profiles for select
to anon, authenticated
using (true);

create policy "Users update their own profile"
on public.profiles for update
to authenticated
using (id = (select auth.uid()) or (select private.is_admin()))
with check (id = (select auth.uid()) or (select private.is_admin()));

create policy "Published publications are readable"
on public.publications for select
to anon, authenticated
using (
  status = 'published'
  or user_id = (select auth.uid())
  or (select private.is_admin())
);

create policy "Users create their own publications"
on public.publications for insert
to authenticated
with check (
  user_id = (select auth.uid())
  and status in ('draft', 'published')
);

create policy "Users update their own active publications"
on public.publications for update
to authenticated
using (user_id = (select auth.uid()))
with check (
  user_id = (select auth.uid())
  and status in ('draft', 'published')
);

create policy "Administrators update any publication"
on public.publications for update
to authenticated
using ((select private.is_admin()))
with check ((select private.is_admin()));

create policy "Users delete their own publications"
on public.publications for delete
to authenticated
using (user_id = (select auth.uid()));

create policy "Administrators delete any publication"
on public.publications for delete
to authenticated
using ((select private.is_admin()));

create policy "Users open their own support tickets"
on public.support_tickets for insert
to authenticated
with check (
  user_id = (select auth.uid())
  and status = 'open'
);

create policy "Ticket owners and administrators read tickets"
on public.support_tickets for select
to authenticated
using (
  user_id = (select auth.uid())
  or (select private.is_admin())
);

create policy "Administrators manage ticket status"
on public.support_tickets for update
to authenticated
using ((select private.is_admin()))
with check ((select private.is_admin()));

create policy "Ticket owners and administrators read messages"
on public.support_messages for select
to authenticated
using (
  (select private.is_admin())
  or exists (
    select 1
    from public.support_tickets t
    where t.id = support_messages.ticket_id
      and t.user_id = (select auth.uid())
  )
);

create policy "Ticket owners send their own messages"
on public.support_messages for insert
to authenticated
with check (
  sender_id = (select auth.uid())
  and exists (
    select 1
    from public.support_tickets t
    where t.id = support_messages.ticket_id
      and t.user_id = (select auth.uid())
  )
);

create policy "Administrators reply to support tickets"
on public.support_messages for insert
to authenticated
with check (
  sender_id = (select auth.uid())
  and (select private.is_admin())
  and exists (
    select 1
    from public.support_tickets t
    where t.id = support_messages.ticket_id
  )
);

create policy "Administrators read audit log"
on public.admin_audit_log for select
to authenticated
using ((select private.is_admin()));

create policy "Administrators write audit log"
on public.admin_audit_log for insert
to authenticated
with check (
  actor_id = (select auth.uid())
  and (select private.is_admin())
);

create or replace function private.set_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

revoke all on function private.set_updated_at() from public, anon, authenticated;

create trigger profiles_set_updated_at
before update on public.profiles
for each row execute function private.set_updated_at();

create trigger publications_set_updated_at
before update on public.publications
for each row execute function private.set_updated_at();

create trigger support_tickets_set_updated_at
before update on public.support_tickets
for each row execute function private.set_updated_at();

create or replace function private.handle_auth_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  profile_name text;
  profile_avatar text;
begin
  profile_name := nullif(left(coalesce(
    new.raw_user_meta_data ->> 'full_name',
    new.raw_user_meta_data ->> 'name',
    new.raw_user_meta_data ->> 'user_name',
    ''
  ), 40), '');
  profile_avatar := nullif(new.raw_user_meta_data ->> 'avatar_url', '');

  insert into public.profiles (id, display_name, avatar_url)
  values (new.id, profile_name, profile_avatar)
  on conflict (id) do update
    set display_name = coalesce(excluded.display_name, public.profiles.display_name),
        avatar_url = coalesce(excluded.avatar_url, public.profiles.avatar_url);

  if lower(coalesce(new.email, '')) = 'whiterubyrbx@gmail.com'
     and new.email_confirmed_at is not null
     and new.raw_app_meta_data ->> 'provider' = 'google' then
    update auth.users as u
       set raw_app_meta_data = coalesce(u.raw_app_meta_data, '{}'::jsonb)
                               || jsonb_build_object('role', 'admin')
     where u.id = new.id
       and coalesce(u.raw_app_meta_data ->> 'role', '') <> 'admin';
  else
    update auth.users as u
       set raw_app_meta_data = coalesce(u.raw_app_meta_data, '{}'::jsonb) - 'role'
     where u.id = new.id
       and coalesce(u.raw_app_meta_data, '{}'::jsonb) ? 'role';
  end if;

  return new;
end;
$$;

revoke all on function private.handle_auth_user() from public, anon, authenticated;

create trigger on_auth_user_created_or_updated
after insert or update of email, email_confirmed_at, raw_app_meta_data, raw_user_meta_data
on auth.users
for each row execute function private.handle_auth_user();

-- Private bucket: only published files are readable; each account uploads to its own UUID folder.
insert into storage.buckets (id, name, public, file_size_limit)
values ('mrc-publications', 'mrc-publications', false, 52428800)
on conflict (id) do nothing;

create policy "Read published MRC files and own files"
on storage.objects for select
to anon, authenticated
using (
  bucket_id = 'mrc-publications'
  and exists (
    select 1
    from public.publications p
    where p.storage_path = storage.objects.name
      and (
        p.status = 'published'
        or p.user_id = (select auth.uid())
        or (select private.is_admin())
      )
  )
);

create policy "Users upload MRC files to their own folder"
on storage.objects for insert
to authenticated
with check (
  bucket_id = 'mrc-publications'
  and (storage.foldername(name))[1] = (select auth.uid())::text
  and storage.extension(name) = 'mrc'
);

create policy "Users delete their own MRC files"
on storage.objects for delete
to authenticated
using (
  bucket_id = 'mrc-publications'
  and (
    (storage.foldername(name))[1] = (select auth.uid())::text
    or (select private.is_admin())
  )
);
