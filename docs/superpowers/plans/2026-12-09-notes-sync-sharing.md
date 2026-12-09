# Синхронизация заметок и совместный доступ: план реализации

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Цель:** заметки хранятся в Supabase, владелец папки может поделиться ею по email, участники читают и правят заметки в общей папке.

**Архитектура:** облако — источник правды, Room — кэш. Запись идёт сначала в облако, потом в Room с серверным id. Синхронизация приводит кэш к серверному состоянию, включая удаление. Доступ проверяется в базе правилами RLS через `private.can_access_folder()`. Делиться можно только через `security definer`-функции. Сетевые вызовы спрятаны за интерфейсами `*RemoteDataSource`, у каждого есть фейк для тестов, как у `FolderRemoteDataSource` из блока 1.

**Стек:** Kotlin 2.4.0 Multiplatform (Android + JVM), Room 2.7.2 KMP, supabase-kt 3.0.0 (postgrest, auth), kotlinx.serialization, Koin 4.2.2, Compose Multiplatform 1.11.1 / Material3, Postgres 17 (Supabase).

**Спек:** [docs/superpowers/specs/2026-12-09-notes-sync-sharing-design.md](../specs/2026-12-09-notes-sync-sharing-design.md). Исполнитель читает спек и план вместе.

## Global Constraints

- Ветки создаются от `feature/supabase-intagration`, PR открывается обратно в неё. Одна задача — одна сессия, один worktree, TDD, ревью через superpowers:requesting-code-review. PR не мержить.
- В новом worktree нет `local.properties`, его нужно скопировать из `/Users/artembelonozhko/AndroidStudioProjects/NoteTakingApp/local.properties`.
- Полная проверка перед PR: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug`.
- Зависимости подключаются только через `gradle/libs.versions.toml`. Пользовательские строки задаются только в `shared/src/commonMain/composeResources/values/strings.xml`, тексты — ровно те, что указаны в плане. Новые строки добавлять в конец файла.
- Тесты с Room и ViewModel лежат в `shared/src/jvmTest`. Используются `createInMemoryDatabase()` и фейки из `testutil/`, для ViewModel — `Dispatchers.setMain(UnconfinedTestDispatcher())`.
- Схема Supabase меняется только SQL-файлами в `supabase/migrations/`. Проект `ntmyvczeurxatxnpzfic`. **Перед `apply_migration` показать SQL пользователю и дождаться его «да».** Бесплатный проект засыпает после недели простоя: если `list_projects` показывает `INACTIVE`, попросить пользователя нажать «Resume project».
- Ручную проверку на Android-эмуляторе и desktop сессия делает сама. Реальные пароли пользователя не вводить: использовать тестовые аккаунты, а если нужен вход в его аккаунт, попросить его войти самому.
- Ошибки из облака не глотаются молча: каждая превращается в доменное исключение (`*SaveException`, `*DeleteException`, `NoteUnavailableException`, `ShareException`) или в `Result.failure`.

## Review Focus

1. **Неизвестный тип блока или битый блок в `content`** (данные из другой версии приложения). Заметка всё равно должна показаться, пропускаются только непонятные блоки. Тест: Task 2, `syncNotes skips unknown block types but keeps note`.
2. **Email с пробелами и в другом регистре** (` Bob@Example.com `). Пользователь должен найтись. Тесты: Task 1, проверка `share_folder` с таким адресом; Task 6, `share trims email before sending`.
3. **Обновление жестом без сети.** Кэш остаётся, пользователь видит «Не удалось обновить». Тесты: Task 2, `syncNotes failure keeps local notes`; Task 3, `refresh failure shows error and keeps notes`.
4. **У участника забрали доступ.** После синхронизации папка и её заметки исчезают с устройства. Тест: Task 4, `syncFolders removes folder missing on server together with its notes`.
5. **Повторная регистрация того же участника** (двойное нажатие «Добавить»). Ожидается понятное сообщение «уже участник», а не общая ошибка сети. Тесты: Task 1, `already_member`; Task 6, `share maps already_member`.

## Порядок и сессии

| Задача | Зависит от | Параллельно с |
|---|---|---|
| 1. Схема Supabase: участники, RLS, функции | — | 2, 4, 6 |
| 2. Заметки: remote + репозиторий | — (ручная проверка после 1) | 1, 4, 6 |
| 4. Папки: владелец, участники, полная синхронизация, Room v3 | — | 1, 2, 6 |
| 6. Совместный доступ: данные | — (ручная проверка после 1) | 1, 2, 4 |
| 3. Заметки: экраны, ошибки, обновление жестом, заглушка картинки | 2, 4 | 5 |
| 5. Выход из аккаунта и чужой кэш, Room v4 | 4 | 3 |
| 7. Совместный доступ: экраны | 1, 3, 5, 6 | — |

Пересечения файлов, о которых нужно знать. Задачи 2 и 4 обе правят `data/model/DbModels.kt`: Task 2 переносит `NoteDto` в отдельный файл, Task 4 правит только `FolderDto`. Задачи 3 и 5 могут обе тронуть `AppNavigation.kt`, но в разных местах.

---

### Task 1: Схема Supabase — участники, правила доступа, функции

**Files:**
- Create: `supabase/migrations/20261209000000_baseline.sql`: текущая схема из спека (раздел «Текущее состояние»). `create table if not exists`, включение RLS. Старые политики оформлены `DO`-блоками с проверкой существования, чтобы файл можно было применить повторно.
- Create: `supabase/migrations/20261209000100_folder_sharing.sql`
- Create: `supabase/tests/folder_sharing_check.sql`: проверочный скрипт, который выполняется в транзакции и в конце делает `rollback`.
- Create: `supabase/README.md`: 5–10 строк о том, что здесь лежит и как применять файлы.

**Interfaces (Produces, имена фиксированы — на них опираются задачи 2, 4, 6):**
- Таблица `public.folder_members(folder_id bigint, user_id uuid, created_at timestamptz default now())`, первичный ключ `(folder_id, user_id)`, внешние ключи `on delete cascade`.
- `public.notes.updated_at timestamptz not null default now()`, триггер `notes_set_updated_at` ставит `now()` на каждый `update`.
- `private.can_access_folder(fid bigint) returns boolean`, `security definer`, `stable`, `set search_path = public`. Схема `private` не открыта через REST API; `usage` и `execute` выданы только `authenticated` (их требуют правила доступа).
- `public.share_folder(p_folder_id bigint, p_email text) returns void`. Ошибки — `raise exception '<код>'` с кодами ровно `not_owner`, `user_not_found`, `cannot_share_with_self`, `already_member`. Email сравнивается как `lower(trim(...))`. Учитываются только пользователи с `email_confirmed_at is not null`.
- `public.get_folder_members(p_folder_id bigint) returns table(user_id uuid, email text)`. Если вызывающий не владелец — `raise exception 'not_owner'`.
- Политики по спеку, раздел «Схема Supabase». Старые политики «Users manage own folders/notes» удаляются (`drop policy if exists`). Права `execute` на функции выдаются роли `authenticated` и отзываются у `public`/`anon`.

- [ ] **Шаг 1: проверочный скрипт.** Сначала пишутся проверки, потом миграция. Скрипт в транзакции создаёт в `auth.users` пользователей A (владелец), B (участник), C (посторонний) и U (с неподтверждённой почтой). Действия от имени пользователя выполняются через `set local role authenticated` и `set local request.jwt.claims = '{"sub":"<uuid>"}'`. Каждая проверка — `DO`-блок, который при нарушении бросает `raise exception 'FAIL: <имя>'`:
  - `owner_shares_with_member`: A вызывает `share_folder(f, ' B@Example.com ')` (с пробелами и в другом регистре), после чего B видит папку и её заметки;
  - `stranger_sees_nothing`: C получает 0 строк из `folders` и `notes` этой папки;
  - `member_can_write_notes`: B вставляет и обновляет заметку в папке, и `updated_at` растёт;
  - `member_cannot_delete_folder`: `delete` папки от имени B затрагивает 0 строк;
  - `non_owner_cannot_share`: B вызывает `share_folder` и получает `not_owner`;
  - `unknown_email`: адрес, которого нет в базе, даёт `user_not_found`;
  - `unconfirmed_email`: U даёт `user_not_found`;
  - `share_with_self`: `cannot_share_with_self`;
  - `already_member`: повторный вызов для B даёт `already_member`;
  - `members_list_owner_only`: `get_folder_members` возвращает B для A и бросает `not_owner` для B;
  - `owner_removes_member`: A удаляет строку из `folder_members`, после чего B больше не видит папку.
- [ ] **Шаг 2:** выполнить скрипт через коннектор Supabase (`execute_sql`). Ожидается падение (`FAIL` или «relation folder_members does not exist»). Проверить, что после `rollback` в базе не осталось тестовых данных.
- [ ] **Шаг 3:** написать обе миграции. **Показать пользователю SQL миграций и дождаться одобрения.** Применить их через `apply_migration`, сначала baseline, потом sharing.
- [ ] **Шаг 4:** выполнить скрипт ещё раз. Ожидается, что все проверки прошли и в конце `rollback`. Через `get_advisors` (security) убедиться, что новых предупреждений нет.
- [ ] **Шаг 5:** собранное приложение (текущая ветка) продолжает работать: войти, увидеть свою папку, создать папку. Коммит `feat(db): add folder sharing schema, RLS and share functions`.

---

### Task 2: Заметки — облако и репозиторий

**Files:**
- Create: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/data/model/NoteDto.kt`. Сюда переезжает `NoteDto` из `DbModels.kt` (там его удалить).
- Create: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/data/remote/NoteRemoteDataSource.kt`
- Create: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/domain/exceptions/NoteSaveException.kt`, `NoteUnavailableException.kt`, `NoteDeleteException.kt`
- Modify: `data/local/dao/NoteDao.kt`, `data/repository/NoteRepositoryImpl.kt`, `data/mapper/NoteMapper.kt`, `domain/repository/NoteRepository.kt`, `di/AppModule.kt`
- Create: `domain/usecase/note/SyncNotesUseCase.kt`
- Test: `shared/src/jvmTest/.../data/model/NoteDtoTest.kt`, `shared/src/jvmTest/.../data/repository/NoteRepositoryImplTest.kt`, `shared/src/jvmTest/.../testutil/FakeNoteRemoteDataSource.kt`

**Interfaces:**
- Produces:
  - `@Serializable data class NoteBlockDto(val id: String, val type: String, val content: String, val orderIndex: Double)`
  - `@Serializable data class NoteDto(val id: Long, @SerialName("created_at") val createdAt: String, @SerialName("updated_at") val updatedAt: String, val title: String, val content: List<JsonElement> = emptyList(), @SerialName("folder_id") val folderId: Long, @SerialName("user_id") val userId: String? = null)`. Тип `content` — `List<JsonElement>`, чтобы один битый блок не ронял разбор всей заметки. Блоки разбираются по одному в маппере.
  - `@Serializable data class NoteWriteDto(val title: String, val content: List<NoteBlockDto>, @SerialName("folder_id") val folderId: Long)`
  - `interface NoteRemoteDataSource { suspend fun fetchByFolder(folderId: Long): List<NoteDto>; suspend fun create(note: NoteWriteDto): NoteDto; suspend fun update(id: Long, note: NoteWriteDto): NoteDto?; suspend fun delete(id: Long) }`. `update` возвращает `null`, если строка не вернулась (0 строк: заметки нет или нет доступа). `SupabaseNoteRemoteDataSource(supabase)` делает `update { select() }` и берёт `decodeList().firstOrNull()`.
  - `NoteRepository`: `suspend fun syncNotes(folderId: Long): Result<Unit>`. `insertNote(note: Note)` сохраняет прежний смысл: `id == 0` — создать, иначе обновить. Бросает `NoteSaveException(cause)`, а при обновлении несуществующей заметки — `NoteUnavailableException()`. `deleteNoteById(id)` бросает `NoteDeleteException(cause)`. Все три исключения унаследованы от `Exception`, лежат в `domain/exceptions`. `CancellationException` пробрасывается дальше.
  - `NoteDao.replaceNotesForFolder(folderId: Long, notes: List<NoteWithBlocks>)` с `@Transaction`: удаляет локальные заметки папки, которых нет в списке, затем обновляет или вставляет каждую заметку с её блоками.
  - `class SyncNotesUseCase(repository: NoteRepository) { suspend operator fun invoke(folderId: Long): Result<Unit> }`
  - `FakeNoteRemoteDataSource(var notes: MutableList<NoteDto>, var failWith: Throwable? = null, var updateReturnsNull: Boolean = false)`

- [ ] **Шаг 1: падающие тесты.**

```kotlin
// NoteDtoTest
@Test fun `NoteDto decodes Supabase row with blocks`()          // JSON строки с content=[{"id":"b1","type":"TEXT","content":"hi","orderIndex":1.0}] → 1 элемент content
@Test fun `NoteWriteDto encodes only title content and folder_id`() // ключи ровно {"title","content","folder_id"}

// NoteRepositoryImplTest (in-memory Room; папка id=1 создана заранее)
@Test fun `syncNotes stores server notes with blocks`()          // remote: заметка id=10 с одним TEXT-блоком → getNoteById(10)!!.blocks.single().text == "hi"
@Test fun `syncNotes removes local notes missing on server`()    // локально id=10 и 11, сервер отдаёт только 10 → в Room остаётся одна заметка
@Test fun `syncNotes skips unknown block types but keeps note`() // блоки [TEXT, {"type":"VIDEO",...}, {"oops":1}] → заметка есть, в ней 1 блок
@Test fun `syncNotes failure keeps local notes`()                // remote.failWith = RuntimeException → result.isFailure, локальные заметки на месте
@Test fun `insertNote new note saves with server id`()           // create возвращает id=42 → в Room заметка 42
@Test fun `insertNote offline saves nothing and throws`()        // failWith → assertFailsWith<NoteSaveException>, Room пуста
@Test fun `update of missing note throws NoteUnavailableException`() // updateReturnsNull=true → assertFailsWith<NoteUnavailableException>, локальная версия не изменена
@Test fun `deleteNoteById offline keeps note and throws`()       // failWith → assertFailsWith<NoteDeleteException>, заметка в Room на месте
```

- [ ] **Шаг 2:** `./gradlew :shared:jvmTest --tests "*Note*"`. Ожидается ошибка компиляции: нет `NoteRemoteDataSource`.
- [ ] **Шаг 3:** реализовать по Interfaces. `created_at`/`updated_at` переводятся в миллисекунды через `kotlinx.datetime.Instant.parse`, как уже сделано в `FolderRepositoryImpl.syncFolders`. Существующие вызовы `insertNote` во ViewModel не меняются: исключения обрабатывает Task 3.
- [ ] **Шаг 4:** тот же запуск, ожидаются все PASS. Затем полная проверка.
- [ ] **Шаг 5, вручную (только если Task 1 уже применён в Supabase):** создать заметку на эмуляторе, увидеть строку в `public.notes`. Если Task 1 ещё не применён, записать в PR, что ручная проверка откладывается до Task 3.
- [ ] **Шаг 6:** коммит `feat: sync notes with Supabase (cloud first, Room as cache)`.

---

### Task 4: Папки — владелец, число участников, полная синхронизация

**Files:**
- Modify: `data/model/DbModels.kt` (только `FolderDto`), `data/remote/FolderRemoteDataSource.kt`, `data/local/entity/FolderEntity.kt`, `data/local/dao/FolderDao.kt`, `data/local/AppDatabase.kt`, `data/local/DatabaseFactory.kt`, `data/mapper/FolderMapper.kt`, `domain/model/Folder.kt`, `domain/repository/FolderRepository.kt`, `data/repository/FolderRepositoryImpl.kt`, `domain/usecase/folder/SyncFoldersUseCase.kt`
- Test: `DbModelsTest.kt`, `FolderRepositoryImplTest.kt`, `testutil/FakeFolderRemoteDataSource.kt`, `testutil/FakeFolderRepository.kt`

**Interfaces:**
- Produces:
  - `FolderDto` + `@SerialName("folder_members") val members: List<CountDto> = emptyList()`, `@Serializable data class CountDto(val count: Long)`. `fetchAll()` запрашивает `select(Columns.raw("*, folder_members(count)"))`.
  - `Folder(id: Long, name: String, createdAt: Long, ownerId: String, memberCount: Int)`. В `FolderEntity` те же поля: `ownerId: String`, `memberCount: Int`.
  - `AppDatabase` `version = 3`. В `buildAppDatabase` добавить `.fallbackToDestructiveMigration(dropAllTables = true)`: локальная база — только кэш (спек), `MIGRATION_1_2` остаётся.
  - `FolderDao.replaceAll(folders: List<FolderEntity>)` с `@Transaction`: удаляет папки, которых нет в списке (их заметки уходят каскадом), затем выполняет `upsertAll`.
  - `FolderRepository.syncFolders(): Result<Unit>` и `SyncFoldersUseCase.invoke(): Result<Unit>`. Ошибка больше не печатается в консоль, а возвращается как `Result.failure`.

- [ ] **Шаг 1: падающие тесты.**

```kotlin
@Test fun `FolderDto decodes owner and member count`()   // {"id":1,"name":"W","user_id":"u1","created_at":"…","folder_members":[{"count":2}]} → userId=="u1", members.single().count==2
@Test fun `syncFolders stores owner and member count`()  // → getAllFolders().first().single() == Folder(…, ownerId="u1", memberCount=2)
@Test fun `syncFolders removes folder missing on server together with its notes`() // локально папки 1 и 2 (в 2 есть заметка), сервер отдаёт только 1 → папки 2 нет, заметок папки 2 нет
@Test fun `syncFolders failure returns failure and keeps local data`()
```

- [ ] **Шаг 2:** `./gradlew :shared:jvmTest --tests "*Folder*"`. Ожидается ошибка компиляции.
- [ ] **Шаг 3:** реализовать. В существующих тестах, фейках и `insertFolder` `ownerId` берётся из ответа сервера (`FolderDto.userId`). Если его нет, это `FolderSaveException`, как сейчас с отсутствующим `id`. `MainViewModel` пока игнорирует результат `syncFolders`, обработку ошибок добавит Task 3.
- [ ] **Шаг 4:** все тесты зелёные, полная проверка.
- [ ] **Шаг 5, вручную:** установить сборку поверх старой на эмуляторе. Приложение не падает на смене версии базы, папки подтягиваются из облака заново.
- [ ] **Шаг 6:** коммит `feat: sync folder owner and member count, mirror server folder list`.

---

### Task 6: Совместный доступ — данные

**Files:**
- Create: `data/remote/SharingRemoteDataSource.kt`, `data/model/FolderMemberDto.kt`, `data/repository/SharingRepositoryImpl.kt`, `domain/repository/SharingRepository.kt`, `domain/model/FolderMember.kt`, `domain/exceptions/ShareException.kt`, `domain/usecase/sharing/ShareFolderUseCase.kt`, `GetFolderMembersUseCase.kt`, `RemoveFolderMemberUseCase.kt`
- Modify: `di/AppModule.kt`
- Test: `shared/src/jvmTest/.../data/repository/SharingRepositoryImplTest.kt`, `testutil/FakeSharingRemoteDataSource.kt`

**Interfaces:**
- Produces:
  - `enum class ShareError { NOT_OWNER, USER_NOT_FOUND, CANNOT_SHARE_WITH_SELF, ALREADY_MEMBER, NETWORK, SERVER }`, `class ShareException(val error: ShareError, cause: Throwable? = null) : Exception(cause)`
  - `data class FolderMember(val userId: String, val email: String)`. `@Serializable data class FolderMemberDto(@SerialName("user_id") val userId: String, val email: String)`
  - `interface SharingRemoteDataSource { suspend fun share(folderId: Long, email: String); suspend fun members(folderId: Long): List<FolderMemberDto>; suspend fun removeMember(folderId: Long, userId: String) }`. В Supabase-реализации это `postgrest.rpc("share_folder", …)`, `rpc("get_folder_members", …)` и `delete` из `folder_members`.
  - `interface SharingRepository { suspend fun share(folderId: Long, email: String); suspend fun getMembers(folderId: Long): List<FolderMember>; suspend fun removeMember(folderId: Long, userId: String) }`. Ошибки выбрасываются как `ShareException`. Код ошибки берётся из поля `hint` ответа PostgREST (в supabase-kt 3.0.0 это `RestException.description`) и сравнивается точно с `not_owner`, `user_not_found`, `cannot_share_with_self`, `already_member`. `NETWORK` — только когда запрос не дошёл до сервера (`HttpRequestException`, `HttpRequestTimeoutException`). Остальное, кроме `CancellationException`, превращается в `SERVER`. Перед отправкой email обрезается от пробелов (`trim()`).
  - Use case'ы с одним `invoke` и теми же сигнатурами, что у репозитория.

- [ ] **Шаг 1: падающие тесты.**

```kotlin
@Test fun `share trims email before sending`()        // share(1, "  b@x.com ") → remote получил "b@x.com"
@Test fun `share maps user_not_found`()               // remote бросает RuntimeException("…user_not_found…") → ShareException.error == USER_NOT_FOUND
@Test fun `share maps already_member`()               // аналогично → ALREADY_MEMBER
@Test fun `share maps unknown failure to NETWORK`()   // RuntimeException("timeout") → NETWORK
@Test fun `getMembers maps dto to domain`()
```

- [ ] **Шаг 2:** `./gradlew :shared:jvmTest --tests "*Sharing*"`. Ожидается ошибка компиляции.
- [ ] **Шаг 3:** реализовать и зарегистрировать в Koin.
- [ ] **Шаг 4:** тесты зелёные, полная проверка.
- [ ] **Шаг 5:** ручной проверки в этой задаче нет. SQL проверен в Task 1, сквозной сценарий проверяется в Task 7. Указать это в PR.
- [ ] **Шаг 6:** коммит `feat: add sharing data layer (share, list and remove folder members)`.

---

### Task 3: Заметки — экраны, ошибки, обновление жестом, заглушка картинки

**Files:**
- Modify: `presentation/note_detail/NoteDetailState.kt`, `NoteDetailViewModel.kt`, `presentation/ui/note_detail/NoteDetailScreen.kt`, `presentation/note_list/NoteListState.kt`, `NoteListViewModel.kt`, `presentation/ui/folder/FolderScreen.kt`, `presentation/ui/main/MainState.kt`, `MainViewModel.kt`, `MainScreen.kt`, `presentation/navigation/AppNavigation.kt` (только передача новых колбэков), `di/AppModule.kt`, `strings.xml`
- Test: `shared/src/jvmTest/.../presentation/note_detail/NoteDetailViewModelTest.kt`, `.../presentation/note_list/NoteListViewModelTest.kt`, `MainViewModelTest.kt`, `testutil/FakeNoteRepository.kt`

**Interfaces:**
- Consumes: `NoteRepository.syncNotes`, `SyncNotesUseCase`, `NoteSaveException`, `NoteUnavailableException` (Task 2), `SyncFoldersUseCase(): Result<Unit>` (Task 4).
- Produces:
  - `NoteDetailState.saveError: StringResource? = null`. Показывается в `Snackbar`, а ошибка пустого заголовка остаётся под полем заголовка. `NoteDetailViewModel.onSaveErrorShown()`.
  - `NoteListState.isRefreshing: Boolean`, `refreshError: StringResource?`. `NoteListViewModel.refresh()` вызывается в `init` и по жесту, `onRefreshErrorShown()`.
  - `MainState.isRefreshing`, `refreshError`. `MainViewModel.refresh()` заменяет текущий вызов sync в `init`, `onRefreshErrorShown()`.
  - Жест «потяни вниз» — `PullToRefreshBox` из Material3 на `MainScreen` и `FolderScreen`.
  - Строки: `error_note_save_failed` = «Не удалось сохранить заметку. Проверьте подключение к интернету.», `error_note_unavailable` = «Заметка больше недоступна: её удалили или у вас забрали доступ. Скопируйте текст, чтобы не потерять его.», `error_refresh_failed` = «Не удалось обновить. Проверьте подключение к интернету.», `image_unavailable` = «Изображение доступно только на устройстве автора».
  - Блок-картинка: `AsyncImage` с `error = ` заглушкой — серая плашка с иконкой и текстом `image_unavailable`.

- [ ] **Шаг 1: падающие тесты** (фейковые репозитории, `UnconfinedTestDispatcher`).

```kotlin
@Test fun `save offline shows error and stays on screen`()        // insertNote бросает NoteSaveException → saveError == error_note_save_failed, NavigateBack не отправлен, title и blocks не изменились
@Test fun `save of unavailable note shows unavailable error`()     // NoteUnavailableException → saveError == error_note_unavailable
@Test fun `refresh failure shows error and keeps notes`()          // syncNotes → Result.failure → refreshError == error_refresh_failed, notes из Flow на месте, isRefreshing == false
@Test fun `main refresh failure shows error`()                     // syncFolders → failure → MainState.refreshError == error_refresh_failed
```

- [ ] **Шаг 2:** запуск `./gradlew :shared:jvmTest --tests "*ViewModelTest*"`. Ожидается FAIL или ошибка компиляции.
- [ ] **Шаг 3:** реализовать.
- [ ] **Шаг 4:** тесты зелёные, полная проверка.
- [ ] **Шаг 5, вручную** (нужен применённый Task 1). Эмулятор и desktop под одним аккаунтом:
  - создать заметку на одном устройстве, потянуть вниз на другом — заметка появилась;
  - отредактировать на втором — изменение видно на первом;
  - режим полёта: сохранение показывает ошибку, текст остаётся; потянуть вниз — «Не удалось обновить»;
  - заметка с картинкой с эмулятора на desktop показывает заглушку.
- [ ] **Шаг 6:** коммит `feat: note sync UI with pull to refresh and visible save errors`.

---

### Task 5: Выход из аккаунта и чужой кэш

**Files:**
- Create: `data/local/entity/CacheMetaEntity.kt`, `data/local/dao/CacheDao.kt`, `data/repository/LocalCacheRepositoryImpl.kt`, `domain/repository/LocalCacheRepository.kt`, `domain/usecase/auth/EnsureCacheOwnerUseCase.kt`, `domain/usecase/auth/GetCurrentUserIdUseCase.kt`
- Modify: `data/local/AppDatabase.kt` (`version = 4`, новая сущность и DAO), `domain/repository/AuthRepository.kt`, `data/repository/AuthRepositoryImpl.kt`, `domain/usecase/auth/SignOutUseCase.kt`, `presentation/RootViewModel.kt`, `di/AppModule.kt`, `testutil/FakeAuthRepository.kt`
- Test: `shared/src/jvmTest/.../domain/usecase/auth/SignOutUseCaseTest.kt`, `EnsureCacheOwnerUseCaseTest.kt`, `data/repository/LocalCacheRepositoryImplTest.kt`

**Interfaces:**
- Consumes: Room v3 из Task 4 (destructive fallback уже включён).
- Produces:
  - `AuthRepository.currentUserId(): String?` (реализация: `supabase.auth.currentUserOrNull()?.id`). `GetCurrentUserIdUseCase.invoke(): String?`
  - `@Entity("cache_meta") data class CacheMetaEntity(@PrimaryKey val key: String, val value: String)`. Ключ владельца кэша — `"owner_user_id"`.
  - `interface LocalCacheRepository { suspend fun clearAll(); suspend fun ownerId(): String?; suspend fun setOwnerId(userId: String) }`. `clearAll` удаляет все строки из `folders` (заметки и блоки уходят каскадом) и из `cache_meta`.
  - `SignOutUseCase(authRepository, localCache)`: вызывает `signOut()`, затем **всегда** `clearAll()` и возвращает результат `signOut`.
  - `EnsureCacheOwnerUseCase(authRepository, localCache).invoke()`: если `currentUserId()` равен `null`, ничего не делает. Если `ownerId() != currentUserId()` (включая `null`), вызывает `clearAll()` и `setOwnerId(current)`.
  - `RootViewModel` перед выдачей `AuthStatus.AUTHENTICATED` вызывает `EnsureCacheOwnerUseCase` (`map` в цепочке `authStatus`), поэтому экраны с данными открываются только после проверки.

- [ ] **Шаг 1: падающие тесты.**

```kotlin
@Test fun `signOut clears cache even when server sign-out fails`() // signOutResult = failure → кэш пуст, результат failure
@Test fun `different user clears cache`()   // owner "u1", current "u2" → кэш пуст, ownerId == "u2"
@Test fun `same user keeps cache`()         // owner "u1", current "u1" → папки на месте
@Test fun `unknown owner clears cache`()    // owner null, current "u1" → кэш пуст, ownerId == "u1"
@Test fun `clearAll removes folders notes and blocks`() // in-memory Room
```

- [ ] **Шаг 2:** запуск `./gradlew :shared:jvmTest --tests "*Cache*" --tests "*SignOut*"`. Ожидается ошибка компиляции.
- [ ] **Шаг 3:** реализовать.
- [ ] **Шаг 4:** тесты зелёные, полная проверка.
- [ ] **Шаг 5, вручную:**
  - войти аккаунтом A и подтянуть папки, выйти в режиме полёта — после выхода список папок пуст;
  - войти аккаунтом B — видны только папки B.
- [ ] **Шаг 6:** коммит `fix: wipe local cache on sign-out and when another user signs in`.

---

### Task 7: Совместный доступ — экраны

**Files:**
- Create: `presentation/share/ShareState.kt`, `ShareViewModel.kt`, `presentation/ui/share/ShareScreen.kt`
- Modify: `presentation/navigation/Screen.kt` (маршрут `share/{folderId}`), `AppNavigation.kt`, `presentation/model/FolderUiModel.kt`, `presentation/mapper/FolderUiMapper.kt`, `MainViewModel.kt`, `MainScreen.kt`, `NoteListState.kt`, `NoteListViewModel.kt`, `FolderScreen.kt`, `domain/repository/FolderRepository.kt` + `FolderRepositoryImpl.kt` (`getFolder`), `di/AppModule.kt`, `strings.xml`
- Test: `shared/src/jvmTest/.../presentation/share/ShareViewModelTest.kt`, `MainViewModelTest.kt`, `NoteListViewModelTest.kt`, `testutil/FakeSharingRepository.kt`

**Interfaces:**
- Consumes: `SharingRepository`, `ShareException`, `ShareError`, use case'ы (Task 6); `Folder.ownerId`, `memberCount` (Task 4); `GetCurrentUserIdUseCase` (Task 5); `refresh()` и `PullToRefreshBox` (Task 3).
- Produces:
  - `FolderUiModel` + `isShared: Boolean`, `isOwner: Boolean`. `Folder.toUi(currentUserId: String?)`: `isOwner = ownerId == currentUserId`, `isShared = !isOwner || memberCount > 0`. На карточке папки при `isShared` показывается бейдж `folder_shared_badge`. Удаление папки в `MainScreen` доступно только при `isOwner`. Для участника удаление в Supabase затронуло бы 0 строк, локально папка бы исчезла, а при следующей синхронизации вернулась.
  - `FolderRepository.getFolder(id: Long): Folder?` (из Room). `NoteListState.folderName: String`, `canShare: Boolean`. В шапке `FolderScreen` показывается имя папки вместо общего заголовка, а иконка «Поделиться» видна только при `canShare`.
  - `ShareState(email: String = "", members: List<FolderMember> = emptyList(), isLoading: Boolean = false, error: StringResource? = null)`. `ShareViewModel(folderId)`: `onEmailChange`, `share()` (при успехе очищает email и перезагружает участников), `removeMember(userId)`, `onErrorShown()`.
  - Строки: `folder_shared_badge` = «Общая», `share_title` = «Поделиться папкой», `share_email_hint` = «Email участника», `share_add` = «Добавить», `share_remove` = «Убрать», `share_members_empty` = «Пока никого нет», `share_error_user_not_found` = «Пользователь с таким email не найден», `share_error_self` = «Нельзя поделиться папкой с самим собой», `share_error_already_member` = «Этот пользователь уже участник папки», `share_error_not_owner` = «Делиться папкой может только владелец», `share_error_network` = «Не удалось поделиться. Проверьте подключение к интернету.», `share_error_server` = «Не удалось поделиться. Попробуйте ещё раз позже.» (для `ShareError.SERVER`)

- [ ] **Шаг 1: падающие тесты.**

```kotlin
@Test fun `share success clears email and reloads members`()
@Test fun `share error maps to message`()          // ShareError.USER_NOT_FOUND → error == share_error_user_not_found; ALREADY_MEMBER → share_error_already_member
@Test fun `shared folder shows badge for member`() // ownerId="u1", current="u2" → isShared && !isOwner
@Test fun `own folder with members shows badge`()  // ownerId="u1", current="u1", memberCount=1 → isShared && isOwner
@Test fun `only owner can share`()                 // NoteListState.canShare == (ownerId == current)
@Test fun `member cannot delete shared folder`()   // FolderUiModel.isOwner == false для чужой папки → MainScreen не показывает действие удаления (проверка через состояние)
```

- [ ] **Шаг 2:** запуск `./gradlew :shared:jvmTest --tests "*Share*" --tests "*ViewModelTest*"`. Ожидается FAIL или ошибка компиляции.
- [ ] **Шаг 3:** реализовать. Экран — в текущей визуальной системе приложения: те же цвета темы, отступы и типографика, что на `MainScreen`/`FolderScreen`.
- [ ] **Шаг 4:** тесты зелёные, полная проверка.
- [ ] **Шаг 5, вручную, сквозной сценарий с двумя аккаунтами** (A на эмуляторе, B на desktop; пароль B — тестовый):
  - A делится папкой с B; у B после обновления жестом появилась папка с бейджем «Общая»;
  - B создаёт заметку, A видит её после обновления;
  - у B нет иконки «Поделиться»;
  - A убирает B; у B после обновления папка исчезла;
  - ошибки: несуществующий email, свой email, повторное добавление — показываются тексты из плана.
  - Сделать скриншоты для README (по желанию автора).
- [ ] **Шаг 6:** коммит `feat: share folders by email with members screen and shared badge`.
