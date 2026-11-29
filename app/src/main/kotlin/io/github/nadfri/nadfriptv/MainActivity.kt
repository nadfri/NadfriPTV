package io.github.nadfri.nadfriptv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import io.github.nadfri.nadfriptv.core.designsystem.theme.NpTheme
import io.github.nadfri.nadfriptv.navigation.NadfriNavDisplay
import io.github.nadfri.nadfriptv.navigation.StartViewModel

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NpTheme {
                val startViewModel: StartViewModel = hiltViewModel()
                val start by startViewModel.startRoute.collectAsStateWithLifecycle()
                Box(Modifier.fillMaxSize().background(NpTheme.colors.background)) {
                    start?.let { NadfriNavDisplay(it) }
                }
            }
        }
    }
}
