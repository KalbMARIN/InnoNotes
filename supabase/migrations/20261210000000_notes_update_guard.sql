-- Защита полей заметки при update.
-- Правила доступа проверяют только доступ к папке, поэтому любой участник мог
-- переписать автора (user_id) и дату создания, а также перенести заметку в
-- другую папку: у остальных участников она пропала бы без удаления.
-- Триггер оставляет user_id и created_at прежними, а перенос запрещает
-- ошибкой note_move_forbidden. Приложению перенос не нужен.
-- Имя триггера notes_set_updated_at сохранено, меняется только его функция.

create function public.notes_before_update()
returns trigger
language plpgsql
set search_path = public
as $$
begin
  if new.folder_id is distinct from old.folder_id then
    raise exception 'note_move_forbidden';
  end if;
  new.user_id := old.user_id;
  new.created_at := old.created_at;
  new.updated_at := now();
  return new;
end;
$$;

revoke execute on function public.notes_before_update() from public, anon, authenticated;

drop trigger notes_set_updated_at on public.notes;

create trigger notes_set_updated_at
  before update on public.notes
  for each row execute function public.notes_before_update();

drop function public.set_updated_at();
