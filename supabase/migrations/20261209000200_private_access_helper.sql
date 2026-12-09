-- Помощник правил доступа переезжает из public в непубличную схему private.
-- Схема public доступна через REST API, и любой вошедший пользователь мог
-- вызвать can_access_folder как RPC (предупреждение Supabase 0029). Клиенту
-- эта функция не нужна: её вызывают только правила доступа.
-- share_folder и get_folder_members остаются в public: это и есть API
-- для приложения, владельца они проверяют сами.

create schema if not exists private;
revoke all on schema private from public, anon;
-- Правила доступа выполняются от имени вызывающего, ему нужны usage и execute.
grant usage on schema private to authenticated;

create function private.can_access_folder(fid bigint)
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

revoke execute on function private.can_access_folder(bigint) from public, anon;
grant execute on function private.can_access_folder(bigint) to authenticated;

alter policy "folders_select_owner_or_member" on public.folders
  using (user_id = (select auth.uid()) or private.can_access_folder(id));

alter policy "notes_select_folder_access" on public.notes
  using (private.can_access_folder(folder_id));

alter policy "notes_insert_folder_access" on public.notes
  with check (user_id = (select auth.uid()) and private.can_access_folder(folder_id));

alter policy "notes_update_folder_access" on public.notes
  using (private.can_access_folder(folder_id))
  with check (private.can_access_folder(folder_id));

alter policy "notes_delete_folder_access" on public.notes
  using (private.can_access_folder(folder_id));

drop function public.can_access_folder(bigint);
