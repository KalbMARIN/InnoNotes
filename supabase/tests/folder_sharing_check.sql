-- Проверка схемы совместного доступа к папкам (RLS + функции).
-- Запуск: целиком одним запросом (SQL Editor Supabase или psql от роли postgres).
-- Скрипт работает в транзакции и в конце делает rollback: тестовые пользователи,
-- папки и заметки в базе не остаются. Любая нарушенная проверка бросает
-- исключение 'FAIL: <имя проверки>', и транзакция откатывается.
-- Ожидаемые ошибки функций проверяются и по тексту, и по полю hint:
-- клиент может сравнивать код ошибки точно, по hint.

begin;

-- Тестовые пользователи: A — владелец, B — участник, C — посторонний,
-- U — неподтверждённая почта.
insert into auth.users (id, instance_id, aud, role, email, email_confirmed_at, created_at, updated_at)
values
  ('a0000000-0000-4000-8000-00000000000a', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', 'sharecheck-a@example.com', now(), now(), now()),
  ('b0000000-0000-4000-8000-00000000000b', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', 'sharecheck-b@example.com', now(), now(), now()),
  ('c0000000-0000-4000-8000-00000000000c', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', 'sharecheck-c@example.com', now(), now(), now()),
  ('d0000000-0000-4000-8000-00000000000d', '00000000-0000-0000-0000-000000000000', 'authenticated', 'authenticated', 'sharecheck-u@example.com', null, now(), now());

set local role authenticated;

-- ===== A: создаёт папку и заметку =====
set local request.jwt.claims = '{"sub":"a0000000-0000-4000-8000-00000000000a","role":"authenticated"}';

do $$
declare
  fid bigint;
begin
  insert into public.folders (name) values ('sharecheck folder') returning id into fid;
  perform set_config('sharecheck.fid', fid::text, true);
  insert into public.notes (folder_id, title) values (fid, 'sharecheck owner note');
exception when others then
  raise exception 'FAIL: setup_owner_folder: %', sqlerrm;
end $$;

-- ===== owner_shares_with_member (часть 1: A делится) =====
do $$
begin
  perform public.share_folder(current_setting('sharecheck.fid')::bigint, '  SHARECHECK-B@Example.com ');
exception when others then
  raise exception 'FAIL: owner_shares_with_member: %', sqlerrm;
end $$;

-- ===== owner_shares_with_member (часть 2: B видит папку и заметки) =====
set local request.jwt.claims = '{"sub":"b0000000-0000-4000-8000-00000000000b","role":"authenticated"}';

do $$
declare
  fid bigint := current_setting('sharecheck.fid')::bigint;
begin
  if (select count(*) from public.folders where id = fid) <> 1 then
    raise exception 'FAIL: owner_shares_with_member (folder not visible to member)';
  end if;
  if (select count(*) from public.notes where folder_id = fid) <> 1 then
    raise exception 'FAIL: owner_shares_with_member (notes not visible to member)';
  end if;
end $$;

-- ===== member_can_write_notes =====
do $$
declare
  fid bigint := current_setting('sharecheck.fid')::bigint;
  nid bigint;
  old_ts timestamptz := now() - interval '1 day';
  new_ts timestamptz;
begin
  -- now() внутри транзакции постоянен, поэтому стартовое updated_at задаётся
  -- в прошлом явно: так виден рост после update, который делает триггер.
  insert into public.notes (folder_id, title, updated_at)
  values (fid, 'sharecheck member note', old_ts)
  returning id into nid;

  update public.notes set title = 'sharecheck member note (edited)' where id = nid;
  select updated_at into new_ts from public.notes where id = nid;
  if new_ts is null or new_ts <= old_ts then
    raise exception 'FAIL: member_can_write_notes (updated_at did not grow: %)', new_ts;
  end if;

  -- Участник правит и заметку владельца.
  update public.notes set title = 'sharecheck owner note (edited by member)'
  where folder_id = fid and title = 'sharecheck owner note';
  if not found then
    raise exception 'FAIL: member_can_write_notes (cannot update owner note)';
  end if;
exception when others then
  if sqlerrm like 'FAIL:%' then raise; end if;
  raise exception 'FAIL: member_can_write_notes: %', sqlerrm;
end $$;

-- ===== member_cannot_change_note_author =====
do $$
declare
  fid bigint := current_setting('sharecheck.fid')::bigint;
  r record;
begin
  update public.notes
  set user_id = 'b0000000-0000-4000-8000-00000000000b', created_at = '2000-01-01'
  where folder_id = fid and user_id = 'a0000000-0000-4000-8000-00000000000a';
  select user_id, created_at into r from public.notes
  where folder_id = fid and title like 'sharecheck owner note%';
  if r.user_id <> 'a0000000-0000-4000-8000-00000000000a' or r.created_at = '2000-01-01' then
    raise exception 'FAIL: member_cannot_change_note_author (user_id=%, created_at=%)', r.user_id, r.created_at;
  end if;
exception when others then
  if sqlerrm like 'FAIL:%' then raise; end if;
  raise exception 'FAIL: member_cannot_change_note_author: %', sqlerrm;
end $$;

-- ===== member_cannot_move_note =====
-- Перенос заметки в другую папку запрещён: у остальных участников она
-- пропала бы без удаления.
do $$
declare
  fid bigint := current_setting('sharecheck.fid')::bigint;
  own_fid bigint;
  h text;
begin
  insert into public.folders (name) values ('sharecheck b folder') returning id into own_fid;
  update public.notes set folder_id = own_fid
  where folder_id = fid and title like 'sharecheck owner note%';
  raise exception 'FAIL: member_cannot_move_note (update succeeded)';
exception when others then
  if sqlerrm like 'FAIL:%' then raise; end if;
  get stacked diagnostics h = pg_exception_hint;
  if sqlerrm <> 'note_move_forbidden' or h is distinct from 'note_move_forbidden' then
    raise exception 'FAIL: member_cannot_move_note: got % (hint %)', sqlerrm, h;
  end if;
end $$;

-- ===== member_cannot_update_folder =====
do $$
declare
  n int;
begin
  update public.folders set name = 'hacked' where id = current_setting('sharecheck.fid')::bigint;
  get diagnostics n = row_count;
  if n <> 0 then
    raise exception 'FAIL: member_cannot_update_folder (updated % rows)', n;
  end if;
end $$;

-- ===== member_cannot_delete_folder =====
do $$
declare
  n int;
begin
  delete from public.folders where id = current_setting('sharecheck.fid')::bigint;
  get diagnostics n = row_count;
  if n <> 0 then
    raise exception 'FAIL: member_cannot_delete_folder (deleted % rows)', n;
  end if;
end $$;

-- ===== member_cannot_add_members_directly =====
do $$
begin
  insert into public.folder_members (folder_id, user_id)
  values (current_setting('sharecheck.fid')::bigint, 'c0000000-0000-4000-8000-00000000000c');
  raise exception 'FAIL: member_cannot_add_members_directly (insert succeeded)';
exception when others then
  if sqlerrm like 'FAIL:%' then raise; end if;
end $$;

-- ===== non_owner_cannot_share =====
do $$
declare
  h text;
begin
  perform public.share_folder(current_setting('sharecheck.fid')::bigint, 'sharecheck-c@example.com');
  raise exception 'FAIL: non_owner_cannot_share (no error)';
exception when others then
  get stacked diagnostics h = pg_exception_hint;
  if sqlerrm <> 'not_owner' or h is distinct from 'not_owner' then
    raise exception 'FAIL: non_owner_cannot_share: got % (hint %)', sqlerrm, h;
  end if;
end $$;

-- ===== members_list_owner_only (часть 1: участник получает not_owner) =====
do $$
declare
  h text;
begin
  perform * from public.get_folder_members(current_setting('sharecheck.fid')::bigint);
  raise exception 'FAIL: members_list_owner_only (member got the list)';
exception when others then
  get stacked diagnostics h = pg_exception_hint;
  if sqlerrm <> 'not_owner' or h is distinct from 'not_owner' then
    raise exception 'FAIL: members_list_owner_only: got % (hint %)', sqlerrm, h;
  end if;
end $$;

-- ===== stranger_sees_nothing / stranger_cannot_write_notes =====
set local request.jwt.claims = '{"sub":"c0000000-0000-4000-8000-00000000000c","role":"authenticated"}';

do $$
declare
  fid bigint := current_setting('sharecheck.fid')::bigint;
  n int;
begin
  if (select count(*) from public.folders where id = fid) <> 0 then
    raise exception 'FAIL: stranger_sees_nothing (folder visible)';
  end if;
  if (select count(*) from public.notes where folder_id = fid) <> 0 then
    raise exception 'FAIL: stranger_sees_nothing (notes visible)';
  end if;
  if (select count(*) from public.folder_members where folder_id = fid) <> 0 then
    raise exception 'FAIL: stranger_sees_nothing (members visible)';
  end if;
  update public.notes set title = 'hacked' where folder_id = fid;
  get diagnostics n = row_count;
  if n <> 0 then
    raise exception 'FAIL: stranger_cannot_write_notes (updated % rows)', n;
  end if;
  begin
    insert into public.notes (folder_id, title) values (fid, 'sharecheck stranger note');
    raise exception 'FAIL: stranger_cannot_write_notes (insert succeeded)';
  exception when others then
    if sqlerrm like 'FAIL:%' then raise; end if;
  end;
end $$;

-- ===== Ошибки share_folder от имени владельца =====
set local request.jwt.claims = '{"sub":"a0000000-0000-4000-8000-00000000000a","role":"authenticated"}';

do $$
declare
  h text;
begin
  perform public.share_folder(current_setting('sharecheck.fid')::bigint, 'sharecheck-nobody@example.com');
  raise exception 'FAIL: unknown_email (no error)';
exception when others then
  get stacked diagnostics h = pg_exception_hint;
  if sqlerrm <> 'user_not_found' or h is distinct from 'user_not_found' then
    raise exception 'FAIL: unknown_email: got % (hint %)', sqlerrm, h;
  end if;
end $$;

do $$
declare
  h text;
begin
  perform public.share_folder(current_setting('sharecheck.fid')::bigint, 'sharecheck-u@example.com');
  raise exception 'FAIL: unconfirmed_email (no error)';
exception when others then
  get stacked diagnostics h = pg_exception_hint;
  if sqlerrm <> 'user_not_found' or h is distinct from 'user_not_found' then
    raise exception 'FAIL: unconfirmed_email: got % (hint %)', sqlerrm, h;
  end if;
end $$;

do $$
declare
  h text;
begin
  perform public.share_folder(current_setting('sharecheck.fid')::bigint, 'Sharecheck-A@example.com');
  raise exception 'FAIL: share_with_self (no error)';
exception when others then
  get stacked diagnostics h = pg_exception_hint;
  if sqlerrm <> 'cannot_share_with_self' or h is distinct from 'cannot_share_with_self' then
    raise exception 'FAIL: share_with_self: got % (hint %)', sqlerrm, h;
  end if;
end $$;

do $$
declare
  h text;
begin
  perform public.share_folder(current_setting('sharecheck.fid')::bigint, 'sharecheck-b@example.com');
  raise exception 'FAIL: already_member (no error)';
exception when others then
  get stacked diagnostics h = pg_exception_hint;
  if sqlerrm <> 'already_member' or h is distinct from 'already_member' then
    raise exception 'FAIL: already_member: got % (hint %)', sqlerrm, h;
  end if;
end $$;

-- ===== owner_cannot_transfer_folder =====
do $$
begin
  update public.folders set user_id = 'b0000000-0000-4000-8000-00000000000b'
  where id = current_setting('sharecheck.fid')::bigint;
  raise exception 'FAIL: owner_cannot_transfer_folder (update succeeded)';
exception when others then
  if sqlerrm like 'FAIL:%' then raise; end if;
  if sqlstate <> '42501' then
    raise exception 'FAIL: owner_cannot_transfer_folder: got % %', sqlstate, sqlerrm;
  end if;
end $$;

-- ===== members_list_owner_only (часть 2: владелец видит B) =====
do $$
declare
  fid bigint := current_setting('sharecheck.fid')::bigint;
begin
  if (select count(*) from public.get_folder_members(fid)) <> 1
     or not exists (
       select 1 from public.get_folder_members(fid) m
       where m.user_id = 'b0000000-0000-4000-8000-00000000000b'
         and m.email = 'sharecheck-b@example.com'
     ) then
    raise exception 'FAIL: members_list_owner_only (owner does not see exactly B)';
  end if;
end $$;

-- ===== owner_removes_member =====
do $$
declare
  n int;
begin
  delete from public.folder_members
  where folder_id = current_setting('sharecheck.fid')::bigint
    and user_id = 'b0000000-0000-4000-8000-00000000000b';
  get diagnostics n = row_count;
  if n <> 1 then
    raise exception 'FAIL: owner_removes_member (deleted % rows)', n;
  end if;
end $$;

set local request.jwt.claims = '{"sub":"b0000000-0000-4000-8000-00000000000b","role":"authenticated"}';

do $$
declare
  fid bigint := current_setting('sharecheck.fid')::bigint;
begin
  if (select count(*) from public.folders where id = fid) <> 0
     or (select count(*) from public.notes where folder_id = fid) <> 0 then
    raise exception 'FAIL: owner_removes_member (former member still sees the folder)';
  end if;
end $$;

reset role;

select 'ALL CHECKS PASSED' as result;

rollback;
