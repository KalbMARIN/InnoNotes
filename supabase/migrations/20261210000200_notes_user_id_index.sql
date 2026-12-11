-- Индекс на автора заметки (notes.user_id): нужен для поиска заметок по автору
-- и для проверки внешнего ключа при удалении пользователя из auth.users.

create index if not exists notes_user_id_idx on public.notes (user_id);
