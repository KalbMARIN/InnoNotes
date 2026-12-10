package com.belonozhko.notetakingapp.presentation.ui.folder

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.belonozhko.notetakingapp.presentation.model.NoteUiModel
import com.belonozhko.notetakingapp.presentation.note_list.NoteListState
import notetakingapp.shared.generated.resources.Res
import org.jetbrains.compose.resources.painterResource
import notetakingapp.shared.generated.resources.ic_lucide_chevron_left
import notetakingapp.shared.generated.resources.ic_lucide_share_2
import notetakingapp.shared.generated.resources.ic_lucide_search
import notetakingapp.shared.generated.resources.ic_lucide_plus
import com.belonozhko.notetakingapp.presentation.theme.TextSecondary
import notetakingapp.shared.generated.resources.common_back
import notetakingapp.shared.generated.resources.common_search
import notetakingapp.shared.generated.resources.folder_add_note_desc
import notetakingapp.shared.generated.resources.folder_add_note_text
import notetakingapp.shared.generated.resources.folder_note_date_placeholder
import notetakingapp.shared.generated.resources.folder_screen_default_title
import notetakingapp.shared.generated.resources.share_title
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderScreen(
    state: NoteListState,
    onBackClick: () -> Unit,
    onNoteClick: (Long) -> Unit,
    onAddNoteClick: () -> Unit,
    onShareClick: () -> Unit,
    onRefresh: () -> Unit,
    onRefreshErrorShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.refreshError) {
        val error = state.refreshError ?: return@LaunchedEffect
        // Сначала показываем, потом сбрасываем: сброс меняет ключ эффекта и отменил бы показ.
        // finally — чтобы ошибка не всплыла снова, если пользователь ушёл с экрана во время показа.
        try {
            snackbarHostState.showSnackbar(getString(error))
        } finally {
            onRefreshErrorShown()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        // Пока папка не загрузилась из кэша, показываем общий заголовок.
                        text = state.folderName.ifEmpty { stringResource(Res.string.folder_screen_default_title) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                    if (state.canShare) {
                        IconButton(onClick = onShareClick) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_lucide_share_2),
                                contentDescription = stringResource(Res.string.share_title),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = { /* TODO: Действие для поиска */ }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_search),
                            contentDescription = stringResource(Res.string.common_search),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { paddingValues ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalItemSpacing = 16.dp,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    AddNoteCard(
                        onClick = onAddNoteClick
                    )
                }
                items(state.notes) { note ->
                    NoteCard(
                        note = note,
                        onClick = { onNoteClick(note.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun AddNoteCard(onClick: () -> Unit) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val backgroundColor = primaryColor.copy(alpha = 0.05f)
    val borderColor = primaryColor.copy(alpha = 0.3f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .drawBehind {
                        drawCircle(
                            color = Color.White,
                            style = Fill
                        )
                        drawCircle(
                            color = primaryColor,
                            style = Stroke(
                                width = 1.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_lucide_plus),
                    contentDescription = stringResource(Res.string.folder_add_note_desc),
                    tint = primaryColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = stringResource(Res.string.folder_add_note_text),
                color = Color(0xFF1E1E2D),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun NoteCard(
    note: NoteUiModel,
    onClick: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val shadowColor = primaryColor.copy(alpha = 0.15f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = shadowColor,
                ambientColor = shadowColor
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = note.title,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(0xFF1E1E2D)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = note.previewText,
                fontSize = 14.sp,
                color = TextSecondary,
                lineHeight = 20.sp,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis
            )

//            // 3. Картинка (если есть в моковых данных)
//            if (note.imageUrl != null) {
//                Spacer(modifier = Modifier.height(12.dp))
//                Box(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .height(100.dp)
//                        .clip(RoundedCornerShape(8.dp))
//                        .background(Color(0xFFE0E0E0))
//                )
//            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.displayDate,
                    fontSize = 12.sp,
                    color = TextSecondary
                )

//                if (note.isLocked) {
//                    Icon(
//                        imageVector = Icons.Default.Lock,
//                        contentDescription = "Заблокировано",
//                        tint = Color(0xFFA0A0B0),
//                        modifier = Modifier.size(16.dp)
//                    )
//                }
            }
        }
    }
}
