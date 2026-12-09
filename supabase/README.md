# Supabase

Схема базы проекта `ntmyvczeurxatxnpzfic`: SQL-миграции и проверочный скрипт правил доступа.

- `migrations/` — миграции, применяются по порядку имён:
  - `20261209000000_baseline.sql` — исходная схема (`folders`, `notes`, RLS). Идемпотентна: в облаке таблицы уже были.
  - `20261209000100_folder_sharing.sql` — участники папок (`folder_members`), `notes.updated_at` с триггером, новые правила доступа, функции `share_folder` и `get_folder_members`.
  - `20261209000200_private_access_helper.sql` — помощник правил `can_access_folder` переносится в непубличную схему `private`.
  - `20261210000000_notes_update_guard.sql` — триггер `notes_set_updated_at` при `update` заметки сохраняет `user_id` (автора) и `created_at`, а перенос в другую папку запрещает ошибкой `note_move_forbidden`.
  - `20261210000100_fk_indexes.sql` — индексы на `notes.folder_id` и `folders.user_id`.
  - `20261210000200_notes_user_id_index.sql` — индекс на `notes.user_id` (автор заметки).
  - `20261210000300_definer_empty_search_path.sql` — пустой `search_path` у `security definer` функций: имя без схемы внутри них не найдётся и не будет подменено.
  - `20261210000400_error_hints.sql` — код ошибки дублируется в поле `hint` (текст сообщения прежний): клиент может сравнивать код точно.
- `tests/folder_sharing_check.sql` — проверка правил доступа и функций. Запускается целиком от роли `postgres` (SQL Editor или `psql`). Работает в транзакции и в конце делает `rollback`. Успех — строка `ALL CHECKS PASSED`, нарушение — исключение `FAIL: <имя проверки>`.

Применение: `supabase db push` (Supabase CLI) или по одному файлу в SQL Editor. Изменения схемы — только новыми файлами, уже применённые не правятся.

Предупреждение Supabase 0029 («Signed-In Users Can Execute SECURITY DEFINER Function») на `share_folder` и `get_folder_members` ожидаемо. Приложение вызывает их через RPC. `security definer` им нужен для чтения `auth.users`, а владельца папки каждая проверяет сама.
