package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.OqibBerScreen
import com.example.ui.OqibBerViewModel
import com.example.ui.theme.OqibBerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: OqibBerViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            OqibBerTheme(themePreference = uiState.themePreference) {
                OqibBerScreen(
                    uiState = uiState,
                    onImportUris = viewModel::importDocuments,
                    onOpenDocument = viewModel::openDocument,
                    onRemoveDocument = viewModel::removeDocument,
                    onSelectSentence = viewModel::selectSentence,
                    onPlayPause = viewModel::togglePlayPause,
                    onPrev = viewModel::previousSentence,
                    onNext = viewModel::nextSentence,
                    onSkipRest = viewModel::skipRest,
                    onLanguageSelected = viewModel::setLanguage,
                    onVoiceSelected = viewModel::setVoice,
                    onRateSelected = viewModel::setSpeechRate,
                    onSceneSelected = viewModel::setScene,
                    onUpdateUserName = viewModel::updateUserName,
                    onUpdateSettings = viewModel::updateSettings,
                    onToggleCamera = viewModel::setCameraActive,
                )
            }
        }
    }
}
