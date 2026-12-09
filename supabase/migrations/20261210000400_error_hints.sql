-- Код ошибки дублируется в поле hint.
-- PostgREST отдаёт его отдельным полем ответа, поэтому клиент может сравнивать
-- код точно (hint == 'not_owner'), а не искать подстроку в тексте сообщения.
-- Текст сообщения не меняется, чтобы текущий клиент продолжал работать.
-- create or replace сохраняет права на функции; search_path задаётся заново,
-- как в 20261210000300 (security definer) и 20261210000000 (триггер).

create or replace function public.share_folder(p_folder_id bigint, p_email text)
returns void
language plpgsql
volatile
security definer
set search_path = ''
as $$
declare
  v_caller uuid := auth.uid();
  v_target uuid;
begin
  if v_caller is null or not exists (
    select 1 from public.folders f
    where f.id = p_folder_id and f.user_id = v_caller
  ) then
    raise exception 'not_owner' using hint = 'not_owner';
  end if;

  select u.id into v_target
  from auth.users u
  where lower(trim(u.email)) = lower(trim(p_email))
    and u.email_confirmed_at is not null
  limit 1;

  if v_target is null then
    raise exception 'user_not_found' using hint = 'user_not_found';
  end if;

  if v_target = v_caller then
    raise exception 'cannot_share_with_self' using hint = 'cannot_share_with_self';
  end if;

  insert into public.folder_members (folder_id, user_id)
  values (p_folder_id, v_target)
  on conflict (folder_id, user_id) do nothing;

  if not found then
    raise exception 'already_member' using hint = 'already_member';
  end if;
end;
$$;

create or replace function public.get_folder_members(p_folder_id bigint)
returns table (user_id uuid, email text)
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null or not exists (
    select 1 from public.folders f
    where f.id = p_folder_id and f.user_id = auth.uid()
  ) then
    raise exception 'not_owner' using hint = 'not_owner';
  end if;

  return query
    select m.user_id, u.email::text
    from public.folder_members m
    join auth.users u on u.id = m.user_id
    where m.folder_id = p_folder_id
    order by m.created_at, u.email;
end;
$$;

create or replace function public.notes_before_update()
returns trigger
language plpgsql
set search_path = public
as $$
begin
  if new.folder_id is distinct from old.folder_id then
    raise exception 'note_move_forbidden' using hint = 'note_move_forbidden';
  end if;
  new.user_id := old.user_id;
  new.created_at := old.created_at;
  new.updated_at := now();
  return new;
end;
$$;
