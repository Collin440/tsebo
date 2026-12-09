-- 003_profiles.sql
-- One profile per account. A skeleton row is created at sign-up by a trigger.
-- Clients may read and edit only their own row, and only the columns granted below.

create table public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  handle text unique check (handle ~ '^[a-z0-9_]{3,20}$'),
  display_name text,
  role text check (role in ('student', 'developer', 'engineer', 'researcher', 'professor')),
  role_verified boolean not null default false,
  lens text check (lens in ('student', 'builder', 'engineer', 'research')),
  interests text[] not null default '{}',
  sigil_seed text not null default gen_random_uuid()::text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

alter table public.profiles enable row level security;

create policy "profiles_select_own" on public.profiles
  for select to authenticated
  using ((select auth.uid()) = id);

create policy "profiles_update_own" on public.profiles
  for update to authenticated
  using ((select auth.uid()) = id)
  with check ((select auth.uid()) = id);

-- Column-level permissions: signed-in users can read their row and edit only these fields.
revoke all on public.profiles from anon, authenticated;
grant select on public.profiles to authenticated;
grant update (handle, display_name, role, lens, interests) on public.profiles to authenticated;

-- Keeps updated_at honest, since clients cannot write it.
create function public.set_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

create trigger profiles_set_updated_at
  before update on public.profiles
  for each row execute function public.set_updated_at();

-- Creates the skeleton profile when an account is created.
create function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  insert into public.profiles (id) values (new.id);
  return new;
end;
$$;

revoke execute on function public.handle_new_user() from public, anon, authenticated;

create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();