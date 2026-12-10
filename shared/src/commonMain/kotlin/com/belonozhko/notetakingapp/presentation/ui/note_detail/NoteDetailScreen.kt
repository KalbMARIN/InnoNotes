package com.belonozhko.notetakingapp.presentation.ui.note_detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.SubcomposeAsyncImage
import com.belonozhko.notetakingapp.domain.model.NoteBlock
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailState
import com.belonozhko.notetakingapp.presentation.ui.rememberImagePicker
import notetakingapp.shared.generated.resources.Res
import org.jetbrains.compose.resources.painterResource
import notetakingapp.shared.generated.resources.ic_lucide_chevron_left
import notetakingapp.shared.generated.resources.ic_lucide_check
import notetakingapp.shared.generated.resources.ic_lucide_trash
import notetakingapp.shared.generated.resources.ic_lucide_plus
import notetakingapp.shared.generated.resources.ic_lucide_image_off
import com.belonozhko.notetakingapp.presentation.theme.TextSecondary
import com.belonozhko.notetakingapp.presentation.theme.IconInactive
import notetakingapp.shared.generated.resources.button_add_image
import notetakingapp.shared.generated.resources.button_add_text
import notetakingapp.shared.generated.resources.common_back
import notetakingapp.shared.generated.resources.common_save
import notetakingapp.shared.generated.resources.content_description_delete_block
import notetakingapp.shared.generated.resources.image_unavailable
import notetakingapp.shared.generated.resources.note_block_text_placeholder
import notetakingapp.shared.generated.resources.note_detail_label_title
import notetakingapp.shared.generated.resources.note_detail_title_edit
import notetakingapp.shared.generated.resources.note_detail_title_new
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDetailScreen(
    state: NoteDetailState,
    onTitleChange: (String) -> Unit,
    onBlockTextChange: (blockId: String, newText: String) -> Unit,
    onAddTextBlock: () -> Unit,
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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isNewNote) {
                            stringResource(Res.string.note_detail_title_new)
                        } else {
                            stringResource(Res.string.note_detail_title_edit)
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_chevron_left),
                            contentDescription = stringResource(Res.string.common_back)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { if (!state.isSaving) onSaveClick() }) {
                if (state.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        painter = painterResource(Res.drawable.ic_lucide_check),
                        contentDescription = stringResource(Res.string.common_save)
                    )
                }
            }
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    label = { Text(stringResource(Res.string.note_detail_label_title)) },
                    singleLine = true,
                    isError = state.errorMessage != null,
                    supportingText = {
                        if (state.errorMessage != null) {
                            Text(
                                text = stringResource(state.errorMessage),
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = state.blocks,
                        key = { block -> block.id }
                    ) { block ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                when (block) {
                                    is NoteBlock.Text -> {
                                        OutlinedTextField(
                                            value = block.text,
                                            onValueChange = { onBlockTextChange(block.id, it) },
                                            modifier = Modifier.fillMaxWidth(),
                                            placeholder = { Text(stringResource(Res.string.note_block_text_placeholder)) }
                                        )
                                    }
                                    is NoteBlock.Image -> {
                                        SubcomposeAsyncImage(
                                            model = block.imageUrl,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 400.dp),
                                            contentScale = ContentScale.Fit,
                                            // Картинка хранится только на устройстве автора (путь к файлу),
                                            // на других устройствах её не открыть — показываем заглушку.
                                            error = { ImageUnavailablePlaceholder() }
                                        )
                                    }
                                }
                            }

                            IconButton(onClick = { onDeleteBlock(block.id) }) {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_lucide_trash),
                                    contentDescription = stringResource(Res.string.content_description_delete_block),
                                    tint = TextSecondary
                                )
                            }
                        }
                    }
                }


                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TextButton(onClick = onAddTextBlock) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_plus),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(Res.string.button_add_text))
                    }
                    TextButton(
                        onClick = {
                            // Запускаем наш лаунчер вместо использования константы
                            imagePicker.launch()
                        }
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_plus),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(Res.string.button_add_image))
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageUnavailablePlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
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
