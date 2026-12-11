# Исправление критичных багов: план реализации

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Цель:** чтобы синхронизация папок с Supabase действительно работала и не теряла локальные данные, в приложении была одна база данных, а регистрация с подтверждением почты не пускала в приложение без сессии.

**Архитектура:** сетевые вызовы Supabase выносятся из `FolderRepositoryImpl` за интерфейс `FolderRemoteDataSource`, чтобы репозиторий можно было тестировать на in-memory Room с фейковым remote. Запись папок переходит с `@Insert(REPLACE)` на `@Upsert`, который обновляет строку, а не удаляет её, поэтому каскад не срабатывает. Слои и паттерны не меняются: use case → repository → DAO/remote, Koin, `StateFlow` во ViewModel.

**Стек:** Kotlin 2.4.0 Multiplatform (Android + JVM), Room 2.7.2 (KMP, `BundledSQLiteDriver`), supabase-kt 3.0.0, Koin 4.2.2, kotlinx-coroutines 1.11.0, kotlin-test.

**Источник:** аудит от 2026-12-08 (блок 1 «Критичные баги»), отдельного спека нет. Ниже подтверждённые факты, на которых стоит план:

1. `REPLACE` на папке каскадно удаляет её заметки. Воспроизведено на SQLite: после `INSERT OR REPLACE` в `folders` осталось 0 строк в `notes`.
2. В `shared` не подключён плагин `kotlinx.serialization`: в сборке есть `FolderDto.class`, но нет сгенерированного `FolderDto$$serializer`. Из-за этого `decodeList<FolderDto>()` и `insert(dto)` всегда падают, исключение глотается, и синхронизация никогда не работала. **Включать сериализацию можно только после исправления п. 1**, иначе первый же успешный sync начнёт стирать заметки.
3. База создаётся дважды: через `AppDatabaseHolder.init(createAppDatabase())` в `MainActivity`/`main.kt` и через `single { createAppDatabase() }` в Koin. Холдер больше нигде не читается.
4. Если в Supabase включено подтверждение почты, `signUpWith(Email)` возвращается без сессии, а `AuthViewModel` всё равно ставит `isSuccess = true` и уводит на главный экран.
5. `MainScreen` никак не показывает `state.errorMessage`.

## Global Constraints

- Ветка-основа: `feature/supabase-intagration`. Каждая задача ведётся в своей ветке `fix/<имя>` от неё, а PR открывается обратно в неё.
- Новые зависимости и плагины добавляются только через `gradle/libs.versions.toml`, версии в `build.gradle.kts` не хардкодятся.
- Пользовательские строки пишутся только в `shared/src/commonMain/composeResources/values/strings.xml`, а в ViewModel кладутся как `StringResource`.
- Тесты, где нужны Room или ViewModel, лежат в `shared/src/jvmTest`. Запуск: `./gradlew :shared:jvmTest`.
- Код в `commonMain` не должен импортировать `android.*` или `java.*` сверх того, что там уже есть.
- Перед PR должна проходить полная проверка: `./gradlew :shared:jvmTest :desktopApp:compileKotlin :androidApp:assembleDebug`.

## Review Focus

1. **Повторный sync той же папки.** Это происходит при каждом запуске главного экрана. Заметки должны оставаться на месте, имя папки должно обновиться. Тест: Task 1, `syncFolders keeps notes of already synced folder`.
2. **Sync без сети.** Локальные данные не должны меняться, приложение не должно падать. Тест: Task 1, `syncFolders failure keeps local data`.
3. **Создание папки без сети.** Сейчас папка молча сохраняется с локальным id, который потом совпадает с id из облака. Ожидается видимая ошибка и отсутствие «призрачной» папки. Тесты: Task 2, `insertFolder failure saves nothing and throws` и `addFolder failure shows error and keeps dialog open`.
4. **Лишние поля в запросе на создание папки.** Если отправить `"id": null` или `"user_id": null`, Postgres или RLS отклонят вставку. В запросе должно быть только `name`. Тест: Task 2, `FolderCreateDto encodes only name`.
5. **Регистрация при включённом подтверждении почты.** Пользователь должен остаться на экране входа и увидеть, что нужно подтвердить почту. Тест: Task 4, `signUp without session shows confirmation message and does not navigate`.

## Порядок выполнения и сессии

| Задача | Зависит от | Файлы пересекаются с | Можно параллельно с |
|---|---|---|---|
| 0. Закоммитить текущую работу по Supabase | — | все | — |
| 1. Upsert + remote data source + тестовая инфраструктура | 0 | 2, 4 (build-файлы) | 3 |
| 2. Включить сериализацию, создание папки без сети | 1 | 4 (`strings.xml`) | 3 |
| 3. Одна база данных | 0 | — | 1, 2 |
| 4. Регистрация с подтверждением почты | 2 | 2 (`strings.xml`, `FakeAuthRepository`) | 3 |

Каждая задача выполняется в своей сессии и своём worktree по циклу TDD: падающий тест, код, зелёный тест, коммит. Затем идёт ревью (superpowers:requesting-code-review) и PR в `feature/supabase-intagration`. Следующая задача из цепочки 1 → 2 → 4 стартует только после мержа предыдущей.

---

### Task 0: Зафиксировать текущую работу (делает автор)

Новые worktree создаются из коммитов, поэтому незакоммиченная работа по Supabase в них не попадёт.

- [ ] **Шаг 1:** убедиться, что секретов в diff нет. Ключ `sb_publishable_…` в `SupabaseProvider.kt` публичный, его можно коммитить. Ключ `service_role` коммитить нельзя.
- [ ] **Шаг 2:** закоммитить и запушить.

```bash
git add -A && git commit -m "feat: add Supabase auth and folder sync (WIP)" && git push -u origin feature/supabase-intagration
```

- [ ] **Шаг 3:** проверить в дашборде Supabase таблицу `folders`. Нужны колонки `id bigint generated … as identity`, `name text`, `created_at timestamptz default now()`, `user_id uuid default auth.uid()`. Нужен включённый RLS с политиками select/insert/delete по условию `user_id = auth.uid()`. Если что-то не так, записать отличия: они влияют на Task 2.

---

### Task 1: Синхронизация без потери заметок

**Files:**
- Create: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/data/remote/FolderRemoteDataSource.kt`
- Modify: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/data/local/dao/FolderDao.kt`
- Modify: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/data/repository/FolderRepositoryImpl.kt`
- Modify: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/di/AppModule.kt`
- Modify: `gradle/libs.versions.toml`, `shared/build.gradle.kts` (добавить `kotlinx-coroutines-test` в `jvmTest`)
- Create: `shared/src/jvmTest/kotlin/com/belonozhko/notetakingapp/testutil/TestDatabase.kt`
- Create: `shared/src/jvmTest/kotlin/com/belonozhko/notetakingapp/testutil/FakeFolderRemoteDataSource.kt`
- Create: `shared/src/jvmTest/kotlin/com/belonozhko/notetakingapp/data/repository/FolderRepositoryImplTest.kt`

**Interfaces:**
- Produces:
  - `interface FolderRemoteDataSource { suspend fun fetchAll(): List<FolderDto>; suspend fun create(name: String): FolderDto; suspend fun delete(id: Long) }`
  - `class SupabaseFolderRemoteDataSource(supabase: SupabaseClient) : FolderRemoteDataSource`: переносит в себя текущие вызовы `postgrest["folders"]` из репозитория без изменения поведения.
  - `FolderRepositoryImpl(folderDao: FolderDao, remote: FolderRemoteDataSource)`
  - `FolderDao.upsertAll(folders: List<FolderEntity>)` и `FolderDao.upsertFolder(folder: FolderEntity)` с аннотацией `@Upsert` вместо `insertAll`/`insertFolder` с `REPLACE`.
  - Тестовые утилиты: `fun createInMemoryDatabase(): AppDatabase` (это `Room.inMemoryDatabaseBuilder<AppDatabase>()` + `BundledSQLiteDriver` + `Dispatchers.IO`) и `class FakeFolderRemoteDataSource(var folders: List<FolderDto> = emptyList(), var failWith: Throwable? = null)`. Фейк бросает `failWith`, если он задан. `create` возвращает `FolderDto(id = nextId++, name = name)`, `nextId` начинается с `100`.

- [ ] **Шаг 1: падающие тесты** в `FolderRepositoryImplTest`. Перед каждым тестом создаётся in-memory база, после закрывается.

```kotlin
@Test fun `syncFolders keeps notes of already synced folder`() = runTest {
    db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0))
    db.noteDao().insertNote(NoteEntity(folderId = 1, title = "N", createdAt = 0, updatedAt = 0))
    remote.folders = listOf(FolderDto(id = 1, name = "Work", createdAt = "2026-12-01T10:00:00Z"))
    repository.syncFolders()
    assertEquals(1, db.noteDao().getNotesByFolder(1).first().size)
}

@Test fun `syncFolders updates folder name from server`() = runTest {
    db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Old", createdAt = 0))
    remote.folders = listOf(FolderDto(id = 1, name = "New"))
    repository.syncFolders()
    assertEquals("New", repository.getAllFolders().first().single().name)
}

@Test fun `syncFolders failure keeps local data`() = runTest {
    db.folderDao().upsertFolder(FolderEntity(id = 1, name = "Work", createdAt = 0))
    remote.failWith = RuntimeException("offline")
    repository.syncFolders()
    assertEquals(listOf("Work"), repository.getAllFolders().first().map { it.name })
}
```

- [ ] **Шаг 2:** `./gradlew :shared:jvmTest --tests "*FolderRepositoryImplTest*"`. Ожидается ошибка компиляции: нет `FolderRemoteDataSource` и `upsertFolder`.
- [ ] **Шаг 3:** заменить аннотации в `FolderDao` на `@Upsert` и переименовать методы. Создать `FolderRemoteDataSource` и `SupabaseFolderRemoteDataSource`. В `FolderRepositoryImpl` заменить `supabase` на `remote`. В `AppModule` добавить `single<FolderRemoteDataSource> { SupabaseFolderRemoteDataSource(get()) }`.
- [ ] **Шаг 4:** тот же запуск. Ожидается 3 PASS. Тест `keeps notes` должен падать, если вернуть `REPLACE`: проверить это один раз и откатить.
- [ ] **Шаг 5:** полная проверка из Global Constraints, затем коммит `fix: upsert folders on sync so notes are not cascade-deleted`.

---

### Task 2: Включить сериализацию и честно обрабатывать создание папки без сети

**Решение по поведению:** если папку не удалось создать в облаке, локально она **не** сохраняется, а пользователь видит ошибку в диалоге создания. Настоящий offline-first (UUID на клиенте и очередь отправки) переносится в блок 2 вместе с синхронизацией заметок.

**Files:**
- Modify: `gradle/libs.versions.toml`: плагин `kotlinSerialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }`, библиотека `kotlinx-serialization-json` (1.11.0)
- Modify: `build.gradle.kts` (`apply false`), `shared/build.gradle.kts` (подключить плагин, перенести `kotlinx-serialization-json` из `jvmMain` в `commonMain` через каталог)
- Modify: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/data/model/DbModels.kt`: добавить `FolderCreateDto`
- Modify: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/data/remote/FolderRemoteDataSource.kt`: `create` отправляет `FolderCreateDto`
- Create: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/domain/exceptions/FolderSaveException.kt`
- Modify: `FolderRepositoryImpl.kt`, `MainViewModel.kt`, `MainScreen.kt` (показать ошибку в `AlertDialog`), `strings.xml`
- Create: `shared/src/jvmTest/kotlin/com/belonozhko/notetakingapp/testutil/FakeFolderRepository.kt`, `shared/src/jvmTest/kotlin/com/belonozhko/notetakingapp/testutil/FakeAuthRepository.kt` (поля `signInResult`, `signUpResult`, `signOutResult`, а `authStatus` хранится как `MutableStateFlow`)
- Test: `shared/src/jvmTest/kotlin/com/belonozhko/notetakingapp/data/model/DbModelsTest.kt`, `FolderRepositoryImplTest.kt`, `shared/src/jvmTest/kotlin/com/belonozhko/notetakingapp/presentation/ui/main/MainViewModelTest.kt`

**Interfaces:**
- Consumes: `FolderRemoteDataSource`, `FakeFolderRemoteDataSource`, `createInMemoryDatabase()` из Task 1.
- Produces:
  - `@Serializable data class FolderCreateDto(val name: String)`
  - `class FolderSaveException(cause: Throwable) : Exception(cause)` в `domain/exceptions`
  - `FolderRepository.insertFolder(folder: Folder)`: при ошибке remote бросает `FolderSaveException` и ничего не пишет в Room.
  - Строка `error_folder_save_failed` = «Не удалось создать папку. Проверьте подключение к интернету.»

- [ ] **Шаг 1: падающие тесты.**

```kotlin
// DbModelsTest
@Test fun `FolderDto decodes Supabase row`() {
    val dto = Json { ignoreUnknownKeys = true }.decodeFromString<FolderDto>(
        """{"id":7,"created_at":"2026-12-01T10:00:00+00:00","name":"Work","user_id":"u1"}""")
    assertEquals(FolderDto(7, "2026-12-01T10:00:00+00:00", "Work", "u1"), dto)
}
@Test fun `FolderCreateDto encodes only name`() {
    assertEquals("""{"name":"Work"}""", Json { encodeDefaults = true }.encodeToString(FolderCreateDto("Work")))
}

// FolderRepositoryImplTest
@Test fun `insertFolder saves folder with server id`()          // remote отдаёт id = 100 → в Room лежит папка с id 100 и именем "Work"
@Test fun `insertFolder failure saves nothing and throws`()     // remote.failWith задан → assertFailsWith<FolderSaveException>, getAllFolders() пуст

// MainViewModelTest (Dispatchers.setMain(UnconfinedTestDispatcher()), фейковые FolderRepository и AuthRepository)
@Test fun `addFolder failure shows error and keeps dialog open`() // репозиторий бросает FolderSaveException → errorMessage == Res.string.error_folder_save_failed, showAddDialog == true, newFolderName сохранено
```

- [ ] **Шаг 2:** `./gradlew :shared:jvmTest`. Ожидается, что `FolderDto decodes…` падает с `Serializer for class 'FolderDto' is not found`, а остальные не компилируются.
- [ ] **Шаг 3:** подключить плагин, добавить `FolderCreateDto`, исключение и ветку `catch` в `MainViewModel.addFolder`. Показать `errorMessage` в диалоге через `stringResource`.
- [ ] **Шаг 4:** `./gradlew :shared:jvmTest`. Ожидаются все PASS.
- [ ] **Шаг 5, ручная проверка на реальном Supabase:**
  - залогиниться и создать папку: она появится в таблице `folders` с вашим `user_id`;
  - перезапустить приложение: папка на месте, заметки внутри неё тоже;
  - выключить сеть и попробовать создать папку: появится ошибка в диалоге.
- [ ] **Шаг 6:** полная проверка, затем коммит `fix: enable kotlinx.serialization and fail folder creation visibly when offline`.

---

### Task 3: Одна база данных

**Files:**
- Delete: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/data/local/AppDatabaseHolder.kt`
- Modify: `androidApp/src/main/kotlin/com/belonozhko/notetakingapp/MainActivity.kt`: убрать `AppDatabaseHolder.init(...)` и импорты. `DatabaseContextHolder.init(applicationContext)` **оставить**, он нужен Koin-фабрике.
- Modify: `desktopApp/src/main/kotlin/com/belonozhko/notetakingapp/main.kt`: убрать `AppDatabaseHolder.init(...)` и импорты.

**Interfaces:** не меняются. Единственный источник `AppDatabase` теперь `single<AppDatabase> { createAppDatabase() }` в `AppModule.kt`.

- [ ] **Шаг 1:** удалить холдер и его вызовы.
- [ ] **Шаг 2:** `grep -rn AppDatabaseHolder shared androidApp desktopApp` должен ничего не вывести.
- [ ] **Шаг 3:** полная проверка из Global Constraints, всё зелёное.
- [ ] **Шаг 4, вручную:** `./gradlew :desktopApp:run`, создать заметку в папке, закрыть, открыть снова: заметка на месте. То же на Android-эмуляторе.
- [ ] **Шаг 5:** коммит `fix: create the Room database only once via Koin`.

---

### Task 4: Регистрация с подтверждением почты

**Files:**
- Modify: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/domain/repository/AuthRepository.kt`
- Modify: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/data/repository/AuthRepositoryImpl.kt`
- Modify: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/domain/usecase/auth/SignUpUseCase.kt`
- Modify: `shared/src/commonMain/kotlin/com/belonozhko/notetakingapp/presentation/auth/AuthState.kt`, `AuthViewModel.kt`, `AuthScreen.kt`
- Modify: `strings.xml`
- Modify: `shared/src/jvmTest/kotlin/com/belonozhko/notetakingapp/testutil/FakeAuthRepository.kt`: `signUpResult` становится `Result<SignUpOutcome>`
- Test: `shared/src/jvmTest/kotlin/com/belonozhko/notetakingapp/presentation/auth/AuthViewModelTest.kt`

**Interfaces:**
- Consumes: `kotlinx-coroutines-test` в `jvmTest` из Task 1 и `FakeAuthRepository` из Task 2.
- Produces:
  - `enum class SignUpOutcome { SIGNED_IN, CONFIRMATION_REQUIRED }` в `AuthRepository.kt`
  - `AuthRepository.signUp(email: String, password: String): Result<SignUpOutcome>`. Реализация после `signUpWith(Email)` возвращает `SIGNED_IN`, если `supabase.auth.currentSessionOrNull() != null`, иначе `CONFIRMATION_REQUIRED`.
  - `SignUpUseCase.invoke(email, password): Result<SignUpOutcome>`
  - `AuthState.infoMessage: StringResource? = null`. Сбрасывается в `onEmailChange`/`onPasswordChange`, а `AuthScreen` показывает его цветом `colorScheme.primary`.
  - Строка `auth_confirm_email` = «Мы отправили письмо для подтверждения. Подтвердите почту и войдите.»

- [ ] **Шаг 1: падающие тесты** с `Dispatchers.setMain(UnconfinedTestDispatcher())`, сброс в `@AfterTest`.

```kotlin
@Test fun `signUp without session shows confirmation message and does not navigate`() = runTest {
    auth.signUpResult = Result.success(SignUpOutcome.CONFIRMATION_REQUIRED)
    vm.onEmailChange("a@b.c"); vm.onPasswordChange("secret1")
    vm.signUp()
    with(vm.state.value) {
        assertFalse(isSuccess); assertFalse(isLoading)
        assertEquals(Res.string.auth_confirm_email, infoMessage)
    }
}
@Test fun `signUp with session navigates`() = runTest {
    auth.signUpResult = Result.success(SignUpOutcome.SIGNED_IN)
    vm.onEmailChange("a@b.c"); vm.onPasswordChange("secret1")
    vm.signUp()
    assertTrue(vm.state.value.isSuccess)
}
```

- [ ] **Шаг 2:** `./gradlew :shared:jvmTest --tests "*AuthViewModelTest*"`. Ожидается ошибка компиляции: нет `SignUpOutcome`.
- [ ] **Шаг 3:** реализовать сигнатуры из Interfaces и ветвление в `AuthViewModel.signUp`.
- [ ] **Шаг 4:** тот же запуск. Ожидается 2 PASS.
- [ ] **Шаг 5, вручную:** при включённом в Supabase «Confirm email» зарегистрироваться новым адресом. Ожидается сообщение на экране входа, без перехода на главный экран.
- [ ] **Шаг 6:** полная проверка, затем коммит `fix: keep user on auth screen until email is confirmed`.

---

## Отложено: очистка локальных данных при выходе

Из аудита: после выхода следующий пользователь видит чужие папки. **Сейчас это не исправляем**, потому что заметки пока хранятся только локально. Очистка базы при выходе безвозвратно удалит заметки самого пользователя. Делаем в блоке 2 после синхронизации заметок одним из двух способов: очистка после успешной отправки всех изменений или привязка локальных данных к `user_id`.

Туда же уходят ещё два пункта:
- удалённая в облаке папка остаётся локально;
- удаление при ошибке сети: удалённая без сети папка вернётся при следующем sync.
