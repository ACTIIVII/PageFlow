package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MenuOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ReadingStatsCalculator
import com.example.model.ReadingUiState
import com.example.model.SceneTheme
import com.example.model.SpeechLanguage
import com.example.model.TimerMode
import com.example.ui.components.ControlDock
import com.example.ui.components.EyeCheckCard
import com.example.ui.components.LibraryAndGoalsContent
import com.example.ui.components.ProfileNameDialog
import com.example.ui.components.ReaderPanel
import com.example.ui.components.ScenicBackground
import com.example.ui.components.SettingsDialog
import com.example.ui.theme.LocalExtendedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OqibBerScreen(
    uiState: ReadingUiState,
    onImportUris: (List<android.net.Uri>) -> Unit,
    onOpenDocument: (String) -> Unit,
    onRemoveDocument: (String) -> Unit,
    onSelectSentence: (Int) -> Unit,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSkipRest: () -> Unit,
    onLanguageSelected: (SpeechLanguage) -> Unit,
    onVoiceSelected: (String) -> Unit,
    onRateSelected: (Float) -> Unit,
    onSceneSelected: (SceneTheme) -> Unit,
    onUpdateUserName: (String) -> Unit,
    onUpdateSettings: (Int, Int, Int, Int) -> Unit,
    onToggleCamera: (Boolean, String?) -> Unit,
) {
    val ext = LocalExtendedColors.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showLibrarySheet by remember { mutableStateOf(false) }
    var sidebarCollapsed by remember { mutableStateOf(false) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportUris(uris)
        }
    }

    val openFilePicker = {
        filePickerLauncher.launch(arrayOf("*/*"))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ScenicBackground(
            scene = uiState.scene,
            isDark = ext.isDark,
            modifier = Modifier.fillMaxSize(),
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            val isWide = maxWidth >= 700.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1100.dp)
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Top Header Area
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProfileCard(
                            userName = uiState.userName,
                            level = uiState.stats.level,
                            totalMinutes = uiState.stats.totalMinutes,
                            levelProgress = uiState.stats.levelProgress,
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.weight(1f),
                        )

                        UploadBannerCard(
                            onClick = openFilePicker,
                            modifier = Modifier.weight(1.4f),
                        )

                        TimerCard(
                            clockText = ReadingStatsCalculator.formatClock(uiState.clockSecondsLeft),
                            timerMode = uiState.timerMode,
                            onSettingsClick = { showSettingsDialog = true },
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProfileCard(
                            userName = uiState.userName,
                            level = uiState.stats.level,
                            totalMinutes = uiState.stats.totalMinutes,
                            levelProgress = uiState.stats.levelProgress,
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.weight(1f),
                        )

                        TimerCard(
                            clockText = ReadingStatsCalculator.formatClock(uiState.clockSecondsLeft),
                            timerMode = uiState.timerMode,
                            onSettingsClick = { showSettingsDialog = true },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = ext.frostedSurface,
                            border = BorderStroke(1.dp, ext.borderLine),
                            modifier = Modifier
                                .weight(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(onClick = openFilePicker)
                                .minimumInteractiveComponentSize()
                                .testTag("top_upload_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.UploadFile,
                                    contentDescription = "Fayl yuklash",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Fayl yuklash",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = ext.frostedSurface,
                            border = BorderStroke(1.dp, ext.borderLine),
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.medium)
                                .clickable { showLibrarySheet = true }
                                .minimumInteractiveComponentSize()
                                .testTag("open_library_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = "Fayllar va maqsad",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Fayllar (${uiState.documents.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // Middle Workspace (Sidebar on Wide + Reader + Camera)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isWide) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = ext.frostedSurface,
                            border = BorderStroke(1.dp, ext.borderLine),
                            modifier = Modifier
                                .then(if (sidebarCollapsed) Modifier else Modifier.width(260.dp))
                                .fillMaxHeight(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                OutlinedButton(
                                    onClick = { sidebarCollapsed = !sidebarCollapsed },
                                    border = BorderStroke(1.dp, ext.borderLine),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("toggle_sidebar_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MenuOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (sidebarCollapsed) "Fayllar" else "Yashirish")
                                }

                                AnimatedVisibility(visible = !sidebarCollapsed) {
                                    Column {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        LibraryAndGoalsContent(
                                            documents = uiState.documents,
                                            activeDocumentId = uiState.activeDocumentId,
                                            stats = uiState.stats,
                                            goalMinutes = uiState.goalMinutes,
                                            scene = uiState.scene,
                                            onSelectDocument = onOpenDocument,
                                            onRemoveDocument = onRemoveDocument,
                                            onSelectScene = onSceneSelected,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EyeCheckCard(
                            isCameraActive = uiState.isCameraActive,
                            message = uiState.cameraMessage,
                            onToggleCamera = onToggleCamera,
                        )

                        ReaderPanel(
                            activeDocument = uiState.activeDocument,
                            currentSentenceIndex = uiState.currentSentenceIndex,
                            isExtracting = uiState.isExtracting,
                            onSelectSentence = onSelectSentence,
                            onUploadClick = openFilePicker,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Bottom Control Dock
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    ControlDock(
                        statusMessage = uiState.statusMessage,
                        isRestStatus = uiState.isRestStatus,
                        timerMode = uiState.timerMode,
                        isPlaying = uiState.isPlaying,
                        hasDocument = uiState.activeSentences.isNotEmpty(),
                        language = uiState.language,
                        availableVoices = uiState.availableVoices,
                        selectedVoiceName = uiState.selectedVoiceName,
                        speechRate = uiState.speechRate,
                        ttsReady = uiState.ttsReady,
                        onPlayPause = onPlayPause,
                        onPrev = onPrev,
                        onNext = onNext,
                        onSkipRest = onSkipRest,
                        onLanguageSelected = onLanguageSelected,
                        onVoiceSelected = onVoiceSelected,
                        onRateSelected = onRateSelected,
                    )
                }
            }
        }
    }

    if (showLibrarySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLibrarySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            LibraryAndGoalsContent(
                documents = uiState.documents,
                activeDocumentId = uiState.activeDocumentId,
                stats = uiState.stats,
                goalMinutes = uiState.goalMinutes,
                scene = uiState.scene,
                onSelectDocument = { id ->
                    onOpenDocument(id)
                    showLibrarySheet = false
                },
                onRemoveDocument = onRemoveDocument,
                onSelectScene = onSceneSelected,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
            )
        }
    }

    if (showProfileDialog) {
        ProfileNameDialog(
            currentName = uiState.userName,
            onDismiss = { showProfileDialog = false },
            onSave = onUpdateUserName,
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            readMinutes = uiState.readMinutes,
            restMinutes = uiState.restMinutes,
            goalMinutes = uiState.goalMinutes,
            themePreference = uiState.themePreference,
            onDismiss = { showSettingsDialog = false },
            onSave = onUpdateSettings,
        )
    }
}

@Composable
private fun ProfileCard(
    userName: String,
    level: Int,
    totalMinutes: Int,
    levelProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalExtendedColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ext.frostedSurface,
        border = BorderStroke(1.dp, ext.borderLine),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag("profile_card"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = userName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Hisob nomini tahrirlash",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = "Daraja $level ($totalMinutes daq.)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            LinearProgressIndicator(
                progress = { levelProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = ext.borderLine,
            )
        }
    }
}

@Composable
private fun UploadBannerCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalExtendedColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ext.frostedSurface,
        border = BorderStroke(1.dp, ext.borderLine),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag("wide_upload_button"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.UploadFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Fayl yuklash (Word, Excel, PowerPoint, PDF, TXT)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TimerCard(
    clockText: String,
    timerMode: TimerMode,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalExtendedColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = ext.frostedSurface,
        border = BorderStroke(1.dp, ext.borderLine),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                    color = if (timerMode == TimerMode.REST) ext.warning else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (timerMode == TimerMode.READ) "O’qish vaqti" else "Dam olish",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (timerMode == TimerMode.REST) ext.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Sozlama",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
