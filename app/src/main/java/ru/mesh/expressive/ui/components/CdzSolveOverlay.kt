package ru.mesh.expressive.ui.components

import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.mesh.expressive.MeshApplication
import ru.mesh.expressive.feature.cdz.CdzNativeScreen
import ru.mesh.expressive.feature.cdz.CdzSolveViewModel
import ru.mesh.expressive.ui.viewmodel.MeshMainViewModel

/**
 * Полноэкранный нативный решатель ЦДЗ.
 *
 * Это не `Dialog`, а обычный экран внутри основного окна: фон и системные
 * панели полностью перекрываются, под ним не видно док и предыдущий экран.
 * Основное действие «Выполнить/Открыть» открывает именно его, отдельная
 * кнопка «Встроенный браузер» — WebView-оверлей.
 */
@Composable
fun CdzSolveOverlay(viewModel: MeshMainViewModel) {
    val launch by viewModel.activeCdzSolve.collectAsState()
    var lastLaunch by remember { mutableStateOf(launch) }
    LaunchedEffect(launch) {
        if (launch != null) lastLaunch = launch
    }

    AnimatedVisibility(
        visible = launch != null,
        enter = fadeIn(animationSpec = tween(200)),
        exit = fadeOut(animationSpec = tween(160)),
    ) {
        val current = launch ?: lastLaunch
        if (current != null) {
            val context = LocalContext.current
            val application = (context.applicationContext as? Application)
                ?: (MeshApplication.appContext as? Application)
            if (application != null) {
                val solveViewModel: CdzSolveViewModel = viewModel(
                    key = "cdz-solve-${current.nonce}",
                    factory = CdzSolveViewModel.Factory(
                        app = application,
                        sessionManager = viewModel.sessionManager,
                        url = current.url,
                    ),
                )

                Box(modifier = Modifier.fillMaxSize()) {
                    // Непрозрачный слой позади решателя: ловит касания вне
                    // контента и не мешает прокрутке заданий внутри экрана.
                    Surface(
                        modifier = Modifier
                            .fillMaxSize()
                            .blockOverlayInput(),
                        color = MaterialTheme.colorScheme.background,
                    ) {}
                    CdzNativeScreen(
                        viewModel = solveViewModel,
                        onClose = { viewModel.closeCdzSolve() },
                        onOpenResult = { url -> viewModel.openCdzResult(url) },
                        onOpenInBrowser = {
                            viewModel.closeCdzSolve()
                            viewModel.openTestInAppBrowser(current.url, current.title)
                        },
                    )
                }
            }
        }
    }
}