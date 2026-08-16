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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.belonozhko.notetakingapp.domain.model.NoteBlock
import com.belonozhko.notetakingapp.presentation.note_detail.NoteDetailState
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.button_add_image
import notetakingapp.shared.generated.resources.button_add_text
import notetakingapp.shared.generated.resources.common_back
import notetakingapp.shared.generated.resources.common_save
import notetakingapp.shared.generated.resources.content_description_delete_block
import notetakingapp.shared.generated.resources.note_block_image_placeholder
import notetakingapp.shared.generated.resources.note_block_text_placeholder
import notetakingapp.shared.generated.resources.note_detail_label_title
import notetakingapp.shared.generated.resources.note_detail_title_edit
import notetakingapp.shared.generated.resources.note_detail_title_new
import org.jetbrains.compose.resources.stringResource

private const val PLACEHOLDER_IMAGE_URL = "https://example.com/placeholder.jpg"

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
    onBackClick: () -> Unit
) {


    Scaffold(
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
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.common_back)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onSaveClick) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(Res.string.common_save)
                )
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
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(150.dp)
                                                .background(Color.LightGray.copy(alpha = 0.5f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.note_block_image_placeholder, block.imageUrl)
                                            )
                                        }
                                    }
                                }
                            }

                            IconButton(onClick = { onDeleteBlock(block.id) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = stringResource(Res.string.content_description_delete_block),
                                    tint = MaterialTheme.colorScheme.error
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
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(Res.string.button_add_text))
                    }
                    TextButton(
                        onClick = {
                            onAddImageBlock(PLACEHOLDER_IMAGE_URL)
                        }
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = stringResource(Res.string.button_add_image))
                    }
                }
            }
        }
    }
}