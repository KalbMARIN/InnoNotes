package com.belonozhko.notetakingapp.di

import com.belonozhko.notetakingapp.data.local.AppDatabase
import com.belonozhko.notetakingapp.data.local.createAppDatabase
import com.belonozhko.notetakingapp.data.local.dao.CacheDao
import com.belonozhko.notetakingapp.data.local.dao.FolderDao
import com.belonozhko.notetakingapp.data.local.dao.NoteDao
import com.belonozhko.notetakingapp.data.repository.FolderRepositoryImpl
import com.belonozhko.notetakingapp.data.repository.LocalCacheRepositoryImpl
import com.belonozhko.notetakingapp.domain.repository.LocalCacheRepository
import com.belonozhko.notetakingapp.domain.usecase.auth.EnsureCacheOwnerUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.HasSignedInBeforeUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.GetCurrentUserIdUseCase
import com.belonozhko.notetakingapp.data.repository.NoteRepositoryImpl
import com.belonozhko.notetakingapp.domain.repository.FolderRepository
import com.belonozhko.notetakingapp.domain.repository.NoteRepository
import com.belonozhko.notetakingapp.domain.usecase.folder.DeleteFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.GetFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.GetFoldersUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.InsertFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.DeleteNoteUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.GetNoteByIdUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.GetNotesByFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.InsertNoteUseCase
import com.belonozhko.notetakingapp.presentation.ui.main.MainViewModel
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailViewModel
import com.belonozhko.notetakingapp.presentation.note_list.NoteListViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import com.belonozhko.notetakingapp.data.remote.FolderRemoteDataSource
import com.belonozhko.notetakingapp.data.remote.SupabaseFolderRemoteDataSource
import com.belonozhko.notetakingapp.data.remote.NoteRemoteDataSource
import com.belonozhko.notetakingapp.data.remote.SupabaseNoteRemoteDataSource
import com.belonozhko.notetakingapp.domain.usecase.note.SyncNotesUseCase
import com.belonozhko.notetakingapp.data.remote.provideSupabaseClient
import com.belonozhko.notetakingapp.data.repository.AuthRepositoryImpl
import com.belonozhko.notetakingapp.domain.repository.AuthRepository
import com.belonozhko.notetakingapp.domain.usecase.auth.GetAuthStatusUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.SignInUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.SignOutUseCase
import com.belonozhko.notetakingapp.domain.usecase.auth.SignUpUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.SyncFoldersUseCase
import com.belonozhko.notetakingapp.presentation.RootViewModel
import com.belonozhko.notetakingapp.presentation.auth.AuthViewModel
import com.belonozhko.notetakingapp.data.remote.SharingRemoteDataSource
import com.belonozhko.notetakingapp.data.remote.SupabaseSharingRemoteDataSource
import com.belonozhko.notetakingapp.data.repository.SharingRepositoryImpl
import com.belonozhko.notetakingapp.domain.repository.SharingRepository
import com.belonozhko.notetakingapp.domain.usecase.sharing.GetFolderMembersUseCase
import com.belonozhko.notetakingapp.domain.usecase.sharing.RemoveFolderMemberUseCase
import com.belonozhko.notetakingapp.domain.usecase.sharing.ShareFolderUseCase
import com.belonozhko.notetakingapp.presentation.share.ShareViewModel

val dataModule = module {

    single<AppDatabase> { createAppDatabase() }

    single { provideSupabaseClient() }

    single<FolderDao> { get<AppDatabase>().folderDao() }
    single<NoteDao> { get<AppDatabase>().noteDao() }
    single<CacheDao> { get<AppDatabase>().cacheDao() }
    single<LocalCacheRepository> { LocalCacheRepositoryImpl(cacheDao = get()) }

    single<FolderRemoteDataSource> { SupabaseFolderRemoteDataSource(supabase = get()) }
    single<FolderRepository> { FolderRepositoryImpl(folderDao = get(), remote = get()) }
    single<NoteRemoteDataSource> { SupabaseNoteRemoteDataSource(supabase = get()) }
    single<NoteRepository> { NoteRepositoryImpl(noteDao = get(), remote = get()) }

    single<AuthRepository> { AuthRepositoryImpl(supabase = get()) }

    factory { SignInUseCase(repository = get()) }
    factory { SignUpUseCase(repository = get()) }
}


val domainModule = module {
    factory { GetFoldersUseCase(repository = get()) }
    factory { GetFolderUseCase(repository = get()) }
    factory { InsertFolderUseCase(repository = get()) }
    factory { DeleteFolderUseCase(repository = get()) }

    factory { SignOutUseCase(authRepository = get(), localCache = get()) }
    factory { EnsureCacheOwnerUseCase(authRepository = get(), localCache = get()) }
    factory { HasSignedInBeforeUseCase(localCache = get()) }
    factory { GetCurrentUserIdUseCase(repository = get()) }
    factory { SyncFoldersUseCase(get()) }

    factory { GetNotesByFolderUseCase(repository = get()) }
    factory { GetNoteByIdUseCase(repository = get()) }
    factory { InsertNoteUseCase(repository = get()) }
    factory { DeleteNoteUseCase(repository = get()) }
    factory { SyncNotesUseCase(repository = get()) }

    factory { GetAuthStatusUseCase(repository = get()) }
}


val presentationModule = module {
    viewModel {
        RootViewModel(
            getAuthStatusUseCase = get(),
            ensureCacheOwnerUseCase = get(),
            hasSignedInBeforeUseCase = get()
        )
    }

    viewModel {
        MainViewModel(
            getFoldersUseCase = get(),
            insertFolderUseCase = get(),
            deleteFolderUseCase = get(),
            signOutUseCase = get(),
            syncFoldersUseCase = get(),
            getCurrentUserIdUseCase = get()
        )

    }

    viewModel { (folderId: Long) ->
        NoteListViewModel(
            getNotesByFolderUseCase = get(),
            insertNoteUseCase = get(),
            deleteNoteUseCase = get(),
            syncNotesUseCase = get(),
            getFolderUseCase = get(),
            getCurrentUserIdUseCase = get(),
            folderId = folderId
        )
    }

    viewModel { (folderId: Long, noteId: Long?) ->
        NoteDetailViewModel(
            getNoteByIdUseCase = get(),
            insertNoteUseCase = get(),
            folderId = folderId,
            noteId = noteId
        )
    }

    viewModel { AuthViewModel(signInUseCase = get(), signUpUseCase = get()) }
}

// Совместный доступ к папкам: отдельный модуль, чтобы не пересекаться с правками папок и заметок.
val sharingModule = module {
    single<SharingRemoteDataSource> { SupabaseSharingRemoteDataSource(supabase = get()) }
    single<SharingRepository> { SharingRepositoryImpl(remote = get()) }

    factory { ShareFolderUseCase(repository = get()) }
    factory { GetFolderMembersUseCase(repository = get()) }
    factory { RemoveFolderMemberUseCase(repository = get()) }

    viewModel { (folderId: Long) ->
        ShareViewModel(
            shareFolderUseCase = get(),
            getFolderMembersUseCase = get(),
            removeFolderMemberUseCase = get(),
            syncFoldersUseCase = get(),
            folderId = folderId
        )
    }
}

val appModules = listOf(dataModule, domainModule, presentationModule, sharingModule)