package com.belonozhko.notetakingapp.presentation.note_detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.belonozhko.notetakingapp.domain.exceptions.InvalidNoteException
import com.belonozhko.notetakingapp.domain.exceptions.NoteSaveException
import com.belonozhko.notetakingapp.domain.exceptions.NoteUnavailableException
import com.belonozhko.notetakingapp.domain.model.NoteBlock
import com.belonozhko.notetakingapp.domain.usecase.note.GetNoteByIdUseCase
import com.belonozhko.notetakingapp.domain.usecase.note.InsertNoteUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.error_empty_note_title
import notetakingapp.shared.generated.resources.error_note_save_failed
import notetakingapp.shared.generated.resources.error_note_unavailable


sealed interface NoteDetailEffect {
    data object NavigateBack : NoteDetailEffect
}

class NoteDetailViewModel(
    private val getNoteByIdUseCase: GetNoteByIdUseCase,
    private val insertNoteUseCase: InsertNoteUseCase,
    private val folderId: Long,
    private val noteId: Long?
) : ViewModel() {

    private val _state = MutableStateFlow(NoteDetailState())
    val state: StateFlow<NoteDetailState> = _state.asStateFlow()

    private val _effect = MutableSharedFlow<NoteDetailEffect>()

    private var idCounter = 0
    val effect = _effect.asSharedFlow()

    init {
        if (noteId != null) {
            _state.update { it.copy(isNewNote = false) }
            loadNote(noteId)
        } else {
            // У новой заметки даты изменения ещё нет: в строке даты показываем момент открытия.
            _state.update { it.copy(updatedAt = System.currentTimeMillis()) }
            addTextBlock()
        }
    }

    private fun loadNote(id: Long) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }

            val note = getNoteByIdUseCase(id)
            if (note != null) {
                _state.update { it.copy(
                    title = note.title,
                    blocks = withTextAfterImages(note.blocks),
                    originalCreatedAt = note.createdAt,
                    updatedAt = note.updatedAt,
                    isLoading = false
                ) }
            } else {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onTitleChange(newTitle: String) {
        _state.update { it.copy(title = newTitle) }
    }

    fun addTextBlock() {
        _state.update { currentState ->
            currentState.copy(blocks = currentState.blocks + emptyTextBlock(currentState.blocks))
        }
    }

    fun addImageBlock(imageUrl: String) {
        _state.update { currentState ->
            // Пустой абзац в конце — это просто место для ввода: картинка встаёт вместо него.
            val blocks = currentState.blocks.let { current ->
                val last = current.lastOrNull()
                if (last is NoteBlock.Text && last.text.isBlank()) current.dropLast(1) else current
            }
            val newIndex = getNextOrderIndex(blocks)
            val newBlock = NoteBlock.Image(
                id = generateUniqueId(),
                noteId = noteId ?: 0L,
                orderIndex = newIndex,
                imageUrl = imageUrl
            )
            // Текст в редакторе сплошной: после картинки сразу даём место, чтобы продолжить писать.
            currentState.copy(blocks = withTextAfterImages(blocks + newBlock))
        }
    }

    fun updateTextBlock(blockId: String, newText: String) {
        _state.update { currentState ->
            val updatedBlocks = currentState.blocks.map { block ->
                if (block.id == blockId && block is NoteBlock.Text) {
                    block.copy(text = newText)
                } else {
                    block
                }
            }
            currentState.copy(blocks = updatedBlocks)
        }
    }

    fun removeBlock(blockId: String) {
        _state.update { currentState ->
            currentState.copy(
                blocks = withTextAfterImages(currentState.blocks.filterNot { it.id == blockId })
            )
        }
    }

    /**
     * Кнопки «+ Текст» нет: писать можно только в текстовых блоках. Поэтому после каждой картинки,
     * за которой не идёт текст, ставим пустой абзац — между двумя картинками и в конце заметки.
     * `orderIndex` у вставленного абзаца — середина между соседями, порядок остальных не меняется.
     */
    private fun withTextAfterImages(blocks: List<NoteBlock>): List<NoteBlock> {
        if (blocks.isEmpty()) return listOf(emptyTextBlock(blocks))
        val result = mutableListOf<NoteBlock>()
        blocks.forEachIndexed { index, block ->
            result += block
            val next = blocks.getOrNull(index + 1)
            if (block is NoteBlock.Image && next !is NoteBlock.Text) {
                val orderIndex = if (next == null) block.orderIndex + 1.0 else (block.orderIndex + next.orderIndex) / 2
                result += NoteBlock.Text(id = generateUniqueId(), noteId = noteId ?: 0L, orderIndex = orderIndex, text = "")
            }
        }
        return result
    }

    private fun emptyTextBlock(blocks: List<NoteBlock>) = NoteBlock.Text(
        id = generateUniqueId(),
        noteId = noteId ?: 0L,
        orderIndex = getNextOrderIndex(blocks),
        text = ""
    )

    private fun getNextOrderIndex(blocks: List<NoteBlock>): Double {
        val maxIndex = blocks.maxOfOrNull { it.orderIndex } ?: 0.0
        return maxIndex + 1.0
    }

    private fun generateUniqueId(): String {
        // Счётчик гарантирует разные id у блоков, созданных в одну миллисекунду (ключи LazyColumn).
        return "${System.currentTimeMillis()}_${idCounter++}_${(0..10000).random()}"
    }

    fun saveNote() {
        // Сохранение — запрос в сеть; второе нажатие создало бы дубль заметки и второй NavigateBack.
        if (_state.value.isSaving) return
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                val currentState = _state.value

                insertNoteUseCase(
                    folderId = folderId,
                    title = currentState.title,
                    // Пустые абзацы — служебные места для ввода, в заметку их не сохраняем.
                    blocks = currentState.blocks.filterNot { it is NoteBlock.Text && it.text.isBlank() },
                    noteId = noteId,
                    originalCreatedAt = currentState.originalCreatedAt
                )

                _state.update { it.copy(errorMessage = null, saveError = null, isSaving = false) }

                _effect.emit(NoteDetailEffect.NavigateBack)

            } catch (e: InvalidNoteException) {
                _state.update { it.copy(errorMessage = Res.string.error_empty_note_title, isSaving = false) }
            } catch (e: NoteSaveException) {
                // Остаёмся на экране: текст не потерян, сохранение можно повторить.
                // Заголовок уже не пустой, поэтому старую ошибку под полем убираем.
                _state.update {
                    it.copy(errorMessage = null, saveError = Res.string.error_note_save_failed, isSaving = false)
                }
            } catch (e: NoteUnavailableException) {
                _state.update {
                    it.copy(errorMessage = null, saveError = Res.string.error_note_unavailable, isSaving = false)
                }
            }
        }
    }

    fun onSaveErrorShown() {
        _state.update { it.copy(saveError = null) }
    }

    fun dismissError() {
        _state.update { it.copy(errorMessage = null) }
    }
}