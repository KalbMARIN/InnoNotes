package com.belonozhko.notetakingapp.di

import com.belonozhko.notetakingapp.data.local.AppDatabase
import com.belonozhko.notetakingapp.data.local.createAppDatabase
import com.belonozhko.notetakingapp.data.local.dao.FolderDao
import com.belonozhko.notetakingapp.data.local.dao.NoteDao
import com.belonozhko.notetakingapp.data.repository.FolderRepositoryImpl
import com.belonozhko.notetakingapp.data.repository.NoteRepositoryImpl
import com.belonozhko.notetakingapp.domain.repository.FolderRepository
import com.belonozhko.notetakingapp.domain.repository.NoteRepository
import com.belonozhko.notetakingapp.domain.usecase.folder.DeleteFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.GetFoldersUseCase
import com.belonozhko.notetakingapp.domain.usecase.folder.InsertFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.DeleteNoteUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.GetNoteByIdUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.GetNotesByFolderUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.InsertNoteUseCase
import com.belonozhko.notetakingapp.presentation.folder_list.FolderViewModel
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailViewModel
import com.belonozhko.notetakingapp.presentation.note_list.NoteListViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val dataModule = module {

    single<AppDatabase> { createAppDatabase() }

    single<FolderDao> { get<AppDatabase>().folderDao() }
    single<NoteDao> { get<AppDatabase>().noteDao() }

    single<FolderRepository> { FolderRepositoryImpl(folderDao = get()) }
    single<NoteRepository> { NoteRepositoryImpl(noteDao = get()) }
}


val domainModule = module {
    factory { GetFoldersUseCase(repository = get()) }
    factory { InsertFolderUseCase(repository = get()) }
    factory { DeleteFolderUseCase(repository = get()) }

    factory { GetNotesByFolderUseCase(repository = get()) }
    factory { GetNoteByIdUseCase(repository = get()) }
    factory { InsertNoteUseCase(repository = get()) }
    factory { DeleteNoteUseCase(repository = get()) }
}


val presentationModule = module {
    viewModel { FolderViewModel(get(), get(), get()) }

    viewModel { (folderId: Long) ->
        NoteListViewModel(
            getNotesByFolderUseCase = get(),
            insertNoteUseCase = get(),
            deleteNoteUseCase = get(),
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
}

val appModules = listOf(dataModule, domainModule, presentationModule)