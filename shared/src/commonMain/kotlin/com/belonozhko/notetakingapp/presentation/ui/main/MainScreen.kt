package com.belonozhko.notetakingapp.presentation.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FabPosition
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.belonozhko.notetakingapp.presentation.model.FolderUiModel
import notetakingapp.shared.generated.resources.Res
import notetakingapp.shared.generated.resources.action_sign_out
import notetakingapp.shared.generated.resources.common_add
import notetakingapp.shared.generated.resources.common_cancel
import notetakingapp.shared.generated.resources.common_create
import notetakingapp.shared.generated.resources.folder_shared_badge
import notetakingapp.shared.generated.resources.account_menu_desc
import notetakingapp.shared.generated.resources.ic_lucide_log_out
import notetakingapp.shared.generated.resources.ic_lucide_notebook_pen
import notetakingapp.shared.generated.resources.ic_lucide_plus
import notetakingapp.shared.generated.resources.ic_lucide_settings
import notetakingapp.shared.generated.resources.ic_lucide_user
import notetakingapp.shared.generated.resources.main_dialog_label_folder_name
import notetakingapp.shared.generated.resources.main_dialog_title_new_folder
import notetakingapp.shared.generated.resources.ic_lucide_folder
import notetakingapp.shared.generated.resources.ic_lucide_users
import notetakingapp.shared.generated.resources.ic_lucide_folder_plus
import notetakingapp.shared.generated.resources.main_empty_hint
import notetakingapp.shared.generated.resources.main_empty_title
import notetakingapp.shared.generated.resources.nav_notes
import notetakingapp.shared.generated.resources.nav_settings
import notetakingapp.shared.generated.resources.main_header_title
import com.belonozhko.notetakingapp.presentation.theme.IconInactive
import com.belonozhko.notetakingapp.presentation.theme.TextSecondary
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource


object FolderConfig {
    val backgroundColor = Color.White
    val cornerRadius = 24.dp
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainState,
    onFolderClick: (Long) -> Unit,
    onAddFolderClick: () -> Unit,
    onDialogVisibilityChange: (Boolean) -> Unit,
    onFolderNameChange: (String) -> Unit,
    onSignOutClick: () -> Unit,
    onDeleteErrorShown: () -> Unit,
    onRefresh: () -> Unit,
    onRefreshErrorShown: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }

    // Ошибка удаления не привязана к диалогу, поэтому показываем её в snackbar.
    LaunchedEffect(state.deleteErrorMessage) {
        val error = state.deleteErrorMessage ?: return@LaunchedEffect
        // Сначала показываем, потом сбрасываем: сброс меняет ключ эффекта и отменил бы показ.
        snackbarHostState.showSnackbar(getString(error))
        onDeleteErrorShown()
    }

    LaunchedEffect(state.refreshError) {
        val error = state.refreshError ?: return@LaunchedEffect
        try {
            snackbarHostState.showSnackbar(getString(error))
        } finally {
            onRefreshErrorShown()
        }
    }

    if (state.showAddDialog) {
        AlertDialog(
            onDismissRequest = { onDialogVisibilityChange(false) },
            title = { Text(stringResource(Res.string.main_dialog_title_new_folder)) },
            text = {
                Column {
                    val focusRequester = remember { FocusRequester() }
                    // Диалог открывают, чтобы сразу ввести имя: ставим курсор в поле.
                    LaunchedEffect(Unit) { focusRequester.requestFocus() }
                    OutlinedTextField(
                        value = state.newFolderName,
                        onValueChange = onFolderNameChange,
                        label = { Text(stringResource(Res.string.main_dialog_label_folder_name)) },
                        singleLine = true,
                        isError = state.errorMessage != null,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = {
                            if (state.newFolderName.isNotBlank()) onAddFolderClick()
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                    state.errorMessage?.let { error ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(error),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onAddFolderClick,
                    enabled = state.newFolderName.isNotBlank()
                ) {
                    Text(stringResource(Res.string.common_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { onDialogVisibilityChange(false) }) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            val primaryShadowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)

            FloatingActionButton(
                onClick = { onDialogVisibilityChange(true) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .zIndex(1f)
                    .offset(y = 44.dp)
                    .size(56.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(16.dp),
                        spotColor = primaryShadowColor,
                        ambientColor = primaryShadowColor
                    )

            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_lucide_plus),
                    contentDescription = stringResource(Res.string.common_add),
                    modifier = Modifier.size(28.dp)
                )
            }
        },
        bottomBar = {
            Surface(
                color = Color.White,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 16.dp)
                    .navigationBarsPadding()
                    .shadow(
                        elevation = 16.dp,
                        shape = RoundedCornerShape(24.dp),
                        spotColor = Color.Black.copy(alpha = 0.2f),
                        ambientColor = Color.Black.copy(alpha = 0.04f)
                    )
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 64.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { /* TODO */ }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_notebook_pen),
                            contentDescription = stringResource(Res.string.nav_notes),
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(56.dp))

                    IconButton(onClick = { /* TODO */ }) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_settings),
                            contentDescription = stringResource(Res.string.nav_settings),
                            tint = IconInactive,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            MainHeader(onSignOutClick = onSignOutClick)
            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                if (state.showEmptyState) {
                    EmptyFolders()
                } else {
                    FoldersGrid(
                        folders = state.folders,
                        onFolderClick = onFolderClick
                    )
                }
            }
        }
    }
}

@Composable
fun MainHeader(
    onSignOutClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(Res.string.main_header_title),
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = Color(0xFF1E1E2D)
        )

        // Меню лежит в одном Box с аватаром: так оно открывается под аватаром и не сдвигает его в строке.
        Box {
            val primaryColor = MaterialTheme.colorScheme.primary
            val accountMenuDesc = stringResource(Res.string.account_menu_desc)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(primaryColor.copy(alpha = 0.1f))
                    .clickable(role = Role.Button) { expanded = true }
                    .semantics { contentDescription = accountMenuDesc }
            ) {
                Icon(
                    painter = painterResource(Res.drawable.ic_lucide_user),
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.action_sign_out)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_log_out),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    onClick = {
                        expanded = false
                        onSignOutClick()
                    }
                )
            }
        }
    }
}

@Composable
fun FoldersGrid(
    folders: List<FolderUiModel>,
    onFolderClick: (Long) -> Unit
) {


    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(folders) { folder ->
            FolderCardPlaceholder(
                folder = folder,
                onFolderClick = { onFolderClick(folder.id) }
            )
        }
    }
}

@Composable
fun FolderCardPlaceholder(
    folder: FolderUiModel,
    onFolderClick: () -> Unit
) {
    val primaryThemeColor = MaterialTheme.colorScheme.primary

    val semiTransparentPrimary = primaryThemeColor.copy(alpha = 0.05f)
    val shadowColor = primaryThemeColor.copy(alpha = 0.15f)

    val cardColors = listOf(
        Color(0xFFFFD6E5), Color(0xFFD6FFDE), Color(0xFFD6D6FF), Color(0xFFFFFAD6)
    )
    val folderColor = cardColors[(folder.id % cardColors.size).toInt()]


    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
    ) {

        val scale = maxWidth.value / 160f

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-8 * scale).dp, y = (12 * scale).dp)
                .size((100 * scale).dp)
                .background(semiTransparentPrimary, RoundedCornerShape(10))
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-16 * scale).dp, y = (8 * scale).dp)
                .size((100 * scale).dp)
                .rotate(-10f)
                .background(semiTransparentPrimary, RoundedCornerShape(10))
        )

        // Общая папка: «лист», выглядывающий из-за выреза, закрашен, и на нём значок с людьми.
        if (folder.isShared) {
            SharedCorner(
                scale = scale,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-8 * scale).dp, y = (12 * scale).dp)
            )
        }


        Card(
            shape = FolderShape(),
            colors = CardDefaults.cardColors(containerColor = FolderConfig.backgroundColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxSize()
                .shadow(
                    elevation = (24 * scale).dp,
                    shape = FolderShape(),
                    spotColor = shadowColor,
                    ambientColor = shadowColor
                )
                .clip(FolderShape())
                .clickable { onFolderClick() }
        ) {
            Column(
                modifier = Modifier.padding((24 * scale).dp)
            ) {

                // Бейдж — в ряду с кругом, по центру круга: выше его обрезал бы вырез папки.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size((52 * scale).dp)
                            .clip(CircleShape)
                            .background(folderColor)
                    ) {
                        Icon(
                            painter = painterResource(Res.drawable.ic_lucide_folder),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size((24 * scale).dp)
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = folder.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = Color(0xFF1E1E2D),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = folder.noteCountLabel,
                    color = TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Закрашенный «лист» за вырезом папки со значком общей папки. Лист того же размера, что и задние листы
 * (100 на 160 единиц карточки), видна только его полоска над вырезом — значок стоит по её центру.
 */
@Composable
private fun SharedCorner(scale: Float, modifier: Modifier = Modifier) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val description = stringResource(Res.string.folder_shared_badge)
    Box(
        modifier = modifier
            .size((100 * scale).dp)
            .background(primaryColor.copy(alpha = 0.18f), RoundedCornerShape(10))
            .semantics { contentDescription = description }
    ) {
        // Видимая полоска: правая половина листа, высота до верхнего края выреза (32 - 12 = 20 единиц).
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(width = (52 * scale).dp, height = (20 * scale).dp)
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_lucide_users),
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size((14 * scale).dp)
            )
        }
    }
}

/** Пустой экран без папок: объясняет, что делать дальше, вместо пустого фона. */
@Composable
private fun EmptyFolders() {
    // Прокрутка нужна, чтобы pull-to-refresh срабатывал и на пустом экране.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val primaryColor = MaterialTheme.colorScheme.primary
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(primaryColor.copy(alpha = 0.1f))
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_lucide_folder_plus),
                contentDescription = null,
                tint = primaryColor,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(Res.string.main_empty_title),
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(Res.string.main_empty_hint),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
