-- Пустой search_path у security definer функций (рекомендация Supabase).
-- Эти функции выполняются с правами владельца (postgres). С пустым
-- search_path любое имя без схемы не найдётся вовсе и не будет подменено
-- объектом из другой схемы. Все имена в телах функций уже указаны со схемой,
-- встроенные функции (now, lower, trim) берутся из pg_catalog, который
-- просматривается всегда, поэтому тела не меняются.

alter function private.can_access_folder(bigint) set search_path = '';
alter function public.share_folder(bigint, text) set search_path = '';
alter function public.get_folder_members(bigint) set search_path = '';
