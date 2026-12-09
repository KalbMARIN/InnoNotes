-- Индексы на внешние ключи, по которым фильтруют правила доступа и запросы
-- приложения: заметки папки (notes.folder_id) и папки владельца (folders.user_id).
-- Без них private.can_access_folder и выборка заметок папки читают таблицу целиком.

create index if not exists notes_folder_id_idx on public.notes (folder_id);
create index if not exists folders_user_id_idx on public.folders (user_id);
