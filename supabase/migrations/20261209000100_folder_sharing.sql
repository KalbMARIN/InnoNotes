-- Совместный доступ к папкам: участники, updated_at у заметок, правила доступа
-- (RLS) и функции share_folder / get_folder_members.
-- Владелец папки — folders.user_id; в folder_members хранятся только участники.

-- ---------------------------------------------------------------------------
-- Участники папок
-- ---------------------------------------------------------------------------
create table public.folder_members (
  folder_id  bigint not null references public.folders (id) on delete cascade,
  user_id    uuid not null references auth.users (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (folder_id, user_id)
);

-- Поиск «папки, где я участник» идёт по user_id.
create index folder_members_user_id_idx on public.folder_members (user_id);

alter table public.folder_members enable row level security;

-- ---------------------------------------------------------------------------
-- notes.updated_at: ставится триггером на каждый update
-- ---------------------------------------------------------------------------
alter table public.notes
  add column updated_at timestamptz not null default now();

create function public.set_updated_at()
returns trigger
language plpgsql
set search_path = public
as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

create trigger notes_set_updated_at
  before update on public.notes
  for each row execute function public.set_updated_at();

-- ---------------------------------------------------------------------------
-- Помощник для правил доступа: владелец или участник папки.
-- security definer, чтобы правила folders, notes и folder_members не ссылались
-- друг на друга по кругу.
-- ---------------------------------------------------------------------------
create function public.can_access_folder(fid bigint)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1 from public.folders f
    where f.id = fid and f.user_id = auth.uid()
  ) or exists (
    select 1 from public.folder_members m
    where m.folder_id = fid and m.user_id = auth.uid()
  );
$$;

-- ---------------------------------------------------------------------------
-- Правила доступа (заменяют «Users manage own folders/notes»)
-- ---------------------------------------------------------------------------
drop policy if exists "Users manage own folders" on public.folders;
drop policy if exists "Users manage own notes" on public.notes;

-- folders: видят владелец и участники; создаёт, меняет и удаляет только владелец.
-- Проверка user_id в select стоит первой: в insert ... returning функция
-- can_access_folder ещё не видит только что вставленную строку.
create policy "folders_select_owner_or_member" on public.folders
  for select to authenticated
  using (user_id = (select auth.uid()) or public.can_access_folder(id));

create policy "folders_insert_owner" on public.folders
  for insert to authenticated
  with check (user_id = (select auth.uid()));

create policy "folders_update_owner" on public.folders
  for update to authenticated
  using (user_id = (select auth.uid()))
  with check (user_id = (select auth.uid()));

create policy "folders_delete_owner" on public.folders
  for delete to authenticated
  using (user_id = (select auth.uid()));

-- notes: всё доступно владельцу и участникам папки; автор новой заметки — сам пользователь.
create policy "notes_select_folder_access" on public.notes
  for select to authenticated
  using (public.can_access_folder(folder_id));

create policy "notes_insert_folder_access" on public.notes
  for insert to authenticated
  with check (user_id = (select auth.uid()) and public.can_access_folder(folder_id));

create policy "notes_update_folder_access" on public.notes
  for update to authenticated
  using (public.can_access_folder(folder_id))
  with check (public.can_access_folder(folder_id));

create policy "notes_delete_folder_access" on public.notes
  for delete to authenticated
  using (public.can_access_folder(folder_id));

-- folder_members: видят владелец папки и сам участник; удаляет владелец.
-- Прямого insert нет: участники добавляются только через share_folder.
create policy "folder_members_select_owner_or_self" on public.folder_members
  for select to authenticated
  using (
    user_id = (select auth.uid())
    or exists (
      select 1 from public.folders f
      where f.id = folder_id and f.user_id = (select auth.uid())
    )
  );

create policy "folder_members_delete_owner" on public.folder_members
  for delete to authenticated
  using (
    exists (
      select 1 from public.folders f
      where f.id = folder_id and f.user_id = (select auth.uid())
    )
  );

revoke all on public.folder_members from anon, authenticated;
grant select, delete on public.folder_members to authenticated;

-- ---------------------------------------------------------------------------
-- share_folder: владелец добавляет участника по email.
-- Ошибки (текст исключения): not_owner, user_not_found,
-- cannot_share_with_self, already_member.
-- Учитываются только пользователи с подтверждённой почтой.
-- ---------------------------------------------------------------------------
create function public.share_folder(p_folder_id bigint, p_email text)
returns void
language plpgsql
volatile
security definer
set search_path = public
as $$
declare
  v_caller uuid := auth.uid();
  v_target uuid;
begin
  if v_caller is null or not exists (
    select 1 from public.folders f
    where f.id = p_folder_id and f.user_id = v_caller
  ) then
    raise exception 'not_owner';
  end if;

  select u.id into v_target
  from auth.users u
  where lower(trim(u.email)) = lower(trim(p_email))
    and u.email_confirmed_at is not null
  limit 1;

  if v_target is null then
    raise exception 'user_not_found';
  end if;

  if v_target = v_caller then
    raise exception 'cannot_share_with_self';
  end if;

  insert into public.folder_members (folder_id, user_id)
  values (p_folder_id, v_target)
  on conflict (folder_id, user_id) do nothing;

  if not found then
    raise exception 'already_member';
  end if;
end;
$$;

-- ---------------------------------------------------------------------------
-- get_folder_members: список участников (user_id, email), только для владельца.
-- Нужна, потому что клиент не может читать auth.users.
-- ---------------------------------------------------------------------------
create function public.get_folder_members(p_folder_id bigint)
returns table (user_id uuid, email text)
language plpgsql
stable
security definer
set search_path = public
as $$
begin
  if auth.uid() is null or not exists (
    select 1 from public.folders f
    where f.id = p_folder_id and f.user_id = auth.uid()
  ) then
    raise exception 'not_owner';
  end if;

  return query
    select m.user_id, u.email::text
    from public.folder_members m
    join auth.users u on u.id = m.user_id
    where m.folder_id = p_folder_id
    order by m.created_at, u.email;
end;
$$;

-- ---------------------------------------------------------------------------
-- Права на функции: только вошедшие пользователи.
-- ---------------------------------------------------------------------------
revoke execute on function public.can_access_folder(bigint) from public, anon;
revoke execute on function public.share_folder(bigint, text) from public, anon;
revoke execute on function public.get_folder_members(bigint) from public, anon;
revoke execute on function public.set_updated_at() from public, anon, authenticated;

grant execute on function public.can_access_folder(bigint) to authenticated;
grant execute on function public.share_folder(bigint, text) to authenticated;
grant execute on function public.get_folder_members(bigint) to authenticated;
