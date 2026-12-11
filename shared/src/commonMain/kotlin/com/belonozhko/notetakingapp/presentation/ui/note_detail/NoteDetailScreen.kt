package com.belonozhko.notetakingapp.presentation.ui.note_detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.belonozhko.notetakingapp.domain.model.NoteBlock
import com.belonozhko.notetakingapp.presentation.mapper.formatNoteDate
import com.belonozhko.notetakingapp.presentation.model.asString
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailState
import com.belonozhko.notetakingapp.presentation.theme.IconInactive
import com.belonozhko.notetakingapp.presentation.theme.TextSecondary
import com.belonozhko.notetakingapp.presentation.ui.rememberImagePicker
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.button_add_image
import notetakingapp.shared.generated.resources.common_back
import notetakingapp.shared.generated.resources.common_save
import notetakingapp.shared.generated.resources.content_description_delete_block
import notetakingapp.shared.generated.resources.ic_lucide_chevron_left
import notetakingapp.shared.generated.resources.ic_lucide_image_off
import notetakingapp.shared.generated.resources.ic_lucide_image_plus
import notetakingapp.shared.generated.resources.ic_lucide_x
import notetakingapp.shared.generated.resources.image_unavailable
import notetakingapp.shared.generated.resources.note_detail_image_desc
import notetakingapp.shared.generated.resources.note_detail_label_content
import notetakingapp.shared.generated.resources.note_detail_saving
import notetakingapp.shared.generated.resources.note_block_text_placeholder
import notetakingapp.shared.generated.resources.note_detail_label_title
import notetakingapp.shared.generated.resources.note_detail_title_edit
import notetakingapp.shared.generated.resources.note_detail_title_new
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Поля редактора без рамок: заметка выглядит как документ, а не как форма. */
private val ContentPadding = 24.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    state: NoteDetailState,
    onTitleChange: (String) -> Unit,
    onBlockTextChange: (blockId: String, newText: String) -> Unit,
    onAddImageBlock: (url: String) -> Unit,
    onDeleteBlock: (blockId: String) -> Unit,
    onSaveClick: () -> Unit,
    onBackClick: () -> Unit,
    onSaveErrorShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Ошибка сохранения в облако — в snackbar; ошибка пустого заголовка остаётся под полем.
    LaunchedEffect(state.saveError) {
        val error = state.saveError ?: return@LaunchedEffect
        // Сначала показываем, потом сбрасываем: сброс меняет ключ эффекта и отменил бы показ.
        // finally — чтобы ошибка не всплыла снова, если пользователь ушёл с экрана во время показа.
        try {
            snackbarHostState.showSnackbar(getString(error))
        } finally {
            onSaveErrorShown()
        }
    }

    val imagePicker = rememberImagePicker { selectedPath ->
        if (selectedPath != null) {
            onAddImageBlock(selectedPath)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (state.isNewNote) {
                            stringResource(Res.string.note_detail_title_new)
                        } else {
                            stringResource(Res.string.note_detail_title_edit)
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_chevron_left),
                            contentDescription = stringResource(Res.string.common_back),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { imagePicker.launch() }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_image_plus),
                            contentDescription = stringResource(Res.string.button_add_image),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            SaveButton(
                enabled = state.title.isNotBlank() && !state.isLoading,
                isSaving = state.isSaving,
                onClick = onSaveClick
            )
        }
    ) { paddingValues ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            NoteContent(
                state = state,
                onTitleChange = onTitleChange,
                onBlockTextChange = onBlockTextChange,
                onDeleteBlock = onDeleteBlock,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        }
    }
}

@Composable
private fun NoteContent(
    state: NoteDetailState,
    onTitleChange: (String) -> Unit,
    onBlockTextChange: (blockId: String, newText: String) -> Unit,
    onDeleteBlock: (blockId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstTextBlockId = state.blocks.firstOrNull { it is NoteBlock.Text }?.id
    val lastBlockId = state.blocks.lastOrNull()?.id
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    // Картинка добавляется в конец заметки, а кнопка — вверху: прокручиваем к новой картинке,
    // иначе в длинной заметке после выбора ничего не меняется на экране.
    val imageCount = state.blocks.count { it is NoteBlock.Image }
    val previousImageCount = remember { mutableIntStateOf(imageCount) }
    LaunchedEffect(imageCount) {
        if (imageCount > previousImageCount.intValue) {
            val lastImageIndex = state.blocks.indexOfLast { it is NoteBlock.Image }
            // +1 — первый элемент списка занимает заголовок.
            listState.animateScrollToItem(lastImageIndex + 1)
        }
        previousImageCount.intValue = imageCount
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = ContentPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "title") {
            Column {
                PlainTextField(
                    value = state.title,
                    onValueChange = { newTitle ->
                        // Заголовок однострочный по смыслу, но переносится по словам. Enter с аппаратной
                        // клавиатуры или вставка с переносами не должны попадать в заголовок.
                        if ('\n' in newTitle) {
                            onTitleChange(newTitle.replace("\n", ""))
                            focusManager.moveFocus(FocusDirection.Down)
                        } else {
                            onTitleChange(newTitle)
                        }
                    },
                    label = stringResource(Res.string.note_detail_label_title),
                    placeholder = stringResource(Res.string.note_detail_label_title),
                    textStyle = TextStyle(
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    ),
                    // Крупный жирный текст: для плейсхолдера достаточно 3:1.
                    placeholderColor = IconInactive,
                    imeAction = ImeAction.Next
                )
                state.errorMessage?.let { error ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(error),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.updatedAt?.let { formatNoteDate(it).asString() }.orEmpty(),
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        }

        items(items = state.blocks, key = { block -> block.id }) { block ->
            when (block) {
                is NoteBlock.Text -> PlainTextField(
                    value = block.text,
                    onValueChange = { onBlockTextChange(block.id, it) },
                    label = stringResource(Res.string.note_detail_label_content),
                    placeholder = if (block.id == firstTextBlockId) {
                        stringResource(Res.string.note_block_text_placeholder)
                    } else {
                        null
                    },
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        lineHeight = 24.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    placeholderColor = TextSecondary,
                    // Последний абзац тянется вниз, чтобы по пустому месту под текстом можно было попасть в поле.
                    modifier = if (block.id == lastBlockId) Modifier.heightIn(min = 160.dp) else Modifier
                )

                is NoteBlock.Image -> ImageBlock(
                    imageUrl = block.imageUrl,
                    onRemoveClick = { onDeleteBlock(block.id) }
                )
            }
        }
    }
}

@Composable
private fun PlainTextField(
    value: String,
    onValueChange: (String) -> Unit,
    /** Имя поля для скринридера: рамки и подписи у поля нет, а плейсхолдер исчезает после ввода. */
    label: String,
    placeholder: String?,
    textStyle: TextStyle,
    placeholderColor: Color,
    modifier: Modifier = Modifier,
    imeAction: ImeAction = ImeAction.Default
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = textStyle,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = imeAction
        ),
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = label },
        decorationBox = { innerTextField ->
            Box {
                if (value.isEmpty() && placeholder != null) {
                    Text(text = placeholder, style = textStyle.copy(color = placeholderColor))
                }
                innerTextField()
            }
        }
    )
}

@Composable
private fun ImageBlock(
    imageUrl: String,
    onRemoveClick: () -> Unit
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        SubcomposeAsyncImage(
            model = imageUrl,
            contentDescription = stringResource(Res.string.note_detail_image_desc),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Fit,
            // Картинка хранится только на устройстве автора (путь к файлу),
            // на других устройствах её не открыть — показываем заглушку.
            error = { ImageUnavailablePlaceholder() }
        )
        // Кнопка 48dp для касания, видимый кружок 32dp.
        IconButton(
            onClick = onRemoveClick,
            modifier = Modifier.align(Alignment.TopEnd)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    // Тёмная полупрозрачная подложка: белый крестик виден и на светлом фото, и на заглушке.
                    .background(Color.Black.copy(alpha = 0.45f))
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_lucide_x),
                    contentDescription = stringResource(Res.string.content_description_delete_block),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SaveButton(
    enabled: Boolean,
    isSaving: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Button(
            onClick = { if (!isSaving) onClick() },
            enabled = enabled,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (isSaving) {
                val savingDesc = stringResource(Res.string.note_detail_saving)
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(20.dp)
                        .semantics { contentDescription = savingDesc },
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = stringResource(Res.string.common_save),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
private fun ImageUnavailablePlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(Res.drawable.ic_lucide_image_off),
            contentDescription = null,
            tint = IconInactive,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = stringResource(Res.string.image_unavailable),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
